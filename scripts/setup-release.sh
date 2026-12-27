#!/usr/bin/env bash
# Sets up releases: the key, its place on GitHub, and the rules that protect them. Never show the key in a chat.
set -euo pipefail

repo=sudo-py-dev/WAKit
description="Seven tools for WhatsApp on Android: split long videos for status, save statuses, free space, stickers and more. No ads"
topics="android,kotlin,jetpack-compose,privacy,whatsapp,status-saver,video-splitter,cleaner,stickers"   # with commas, and add what the app is for
folder="$HOME/android-keys/WAKit"
key="$folder/release.p12"

for tool in keytool openssl gh base64; do
  command -v "$tool" > /dev/null || { echo "Please install $tool and try again."; exit 1; }
done
gh auth status > /dev/null 2>&1 || { echo "First run: gh auth login"; exit 1; }

# 1. The environment: only the main branch, and you approve each release
if ! gh api "repos/$repo/environments/release" > /dev/null 2>&1; then
  me=$(gh api user --jq .id)
  gh api -X PUT "repos/$repo/environments/release" --input - > /dev/null <<EOF
{"reviewers": [{"type": "User", "id": $me}],
 "deployment_branch_policy": {"protected_branches": false, "custom_branch_policies": true}}
EOF
  gh api -X POST "repos/$repo/environments/release/deployment-branch-policies" -f name=main > /dev/null
fi

# 2. The key. An old one is never replaced, because that would break updates
saved=$(gh secret list --repo "$repo" --env release)
known=$(gh variable list --repo "$repo" --env release | awk '$1 == "CERTIFICATE_SHA256" { print $2 }')
if [ ! -s "$key" ]; then
  if [ -n "$known" ] || grep -q '^RELEASE_KEY' <<< "$saved"; then echo "GitHub already has a key. Nothing changed."; exit 1; fi
  umask 077
  mkdir -p "$folder"
  openssl rand -hex 24 > "$folder/password.txt"
  KEY_PASSWORD=$(cat "$folder/password.txt") keytool -genkeypair -keystore "$key" -storetype PKCS12 \
    -storepass:env KEY_PASSWORD -alias release -keyalg RSA -keysize 4096 -validity 20000 -dname "CN=WAKit"
fi
KEY_PASSWORD=$(cat "$folder/password.txt")
export KEY_PASSWORD
certificate=$(keytool -exportcert -keystore "$key" -storepass:env KEY_PASSWORD -alias release | openssl dgst -sha256 -r | cut -d' ' -f1)
if [ -n "$known" ] && [ "$known" != "$certificate" ]; then echo "GitHub has a different key. Nothing changed."; exit 1; fi
gh variable set CERTIFICATE_SHA256 --repo "$repo" --env release --body "$certificate"
base64 < "$key" | tr -d '\n' | gh secret set RELEASE_KEY --repo "$repo" --env release
printf %s "$KEY_PASSWORD" | gh secret set RELEASE_KEY_PASSWORD --repo "$repo" --env release

# 3. The rest. A refusal here does not stop the release
try() { # what, link, command
  if "${@:3}" > /dev/null 2>&1; then echo "OK: $1"; else echo "DO BY HAND: $1: https://github.com/$repo/$2"; fi
}
rule() { # name, target, what it covers, rules
  if gh api "repos/$repo/rulesets" --jq '.[].name' | grep -x "$1"; then return 0; fi
  gh api -X POST "repos/$repo/rulesets" --input - <<EOF
{"name": "$1", "target": "$2", "enforcement": "active",
 "conditions": {"ref_name": {"include": ["$3"], "exclude": []}}, "rules": [$4]}
EOF
}
try "main cannot be deleted or rewritten" settings/rules \
  rule "Protect main" branch "~DEFAULT_BRANCH" '{"type": "deletion"}, {"type": "non_fast_forward"}'
try "version tags cannot be moved or deleted" settings/rules \
  rule "Protect versions" tag "refs/tags/v*" '{"type": "deletion"}, {"type": "update"}'
try "a published APK cannot be swapped" settings gh api -X PUT "repos/$repo/immutable-releases"
try "page description" "" gh repo edit "$repo" --description "$description"
try "page topics" "" gh repo edit "$repo" --add-topic "$topics"
try "Dependabot alerts" settings/security_analysis gh api -X PUT "repos/$repo/vulnerability-alerts"
try "private security reports" settings/security_analysis gh api -X PUT "repos/$repo/private-vulnerability-reporting"
try "the label crash" labels gh label create crash --repo "$repo" --color B60205 --force

echo
echo "The key is ready. Certificate: $certificate"
echo "Now save both files from $folder in your password manager. If every copy is lost, the app can never be updated."
echo "Never send them to anyone. The certificate is public, and you can send it."

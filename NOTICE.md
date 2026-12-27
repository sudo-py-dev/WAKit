# What WAKit is made with

WAKit itself is under the [MIT license](LICENSE). These parts are under the [Apache License 2.0](licenses/Apache-2.0.txt):

| Part | What it does | From |
|---|---|---|
| U-2-Net, the small model | Finds the person or thing in a photo, for stickers without a background | [xuebinqin/U-2-Net](https://github.com/xuebinqin/U-2-Net) by Xuebin Qin and others |
| LiteRT | Runs the model on the phone | [google-ai-edge/LiteRT](https://github.com/google-ai-edge/LiteRT) |
| AndroidX, Jetpack Compose, Media3 | The screens, and the parts of a video | [androidx/androidx](https://github.com/androidx/androidx), [androidx/media](https://github.com/androidx/media) |
| Kotlin and its coroutines | The language | [JetBrains/kotlin](https://github.com/JetBrains/kotlin) |
| Material Symbols | The icons | [google/material-design-icons](https://github.com/google/material-design-icons) |

The model was changed: `app/src/main/assets/u2netp.tflite` is `u2netp.onnx` of [rembg](https://github.com/danielgatis/rembg/releases/tag/v0.0.0) with only its first answer, made smaller (float16) with onnx2tf. Its SHA-256:

- before: `309c8469258dda742793dce0ebea8e6dd393174f89934733ecc8b14c76f4ddd8`
- after: `dae43aa5d0e92adfa0d73b06cb8ade668be828b9677e6487e95d6271f517d943`

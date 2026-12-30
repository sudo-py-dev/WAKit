# What WAKit is made with

WAKit itself is under the [MIT license](LICENSE). These parts are under the [Apache License 2.0](licenses/Apache-2.0.txt):

| Part | What it does | From |
|---|---|---|
| U-2-Net, the small model | Finds the person or thing in a photo, for stickers without a background | [xuebinqin/U-2-Net](https://github.com/xuebinqin/U-2-Net) by Xuebin Qin and others |
| MobileNetV3 small, from Keras | The start of the model that finds old junk | [keras-team/keras](https://github.com/keras-team/keras) |
| LiteRT | Runs the models on the phone | [google-ai-edge/LiteRT](https://github.com/google-ai-edge/LiteRT) |
| AndroidX, Jetpack Compose, Media3, Glance, WorkManager, Biometric | The screens, the parts of a video, the widget, and the lock | [androidx/androidx](https://github.com/androidx/androidx), [androidx/media](https://github.com/androidx/media) |
| Kotlin and its coroutines | The language | [JetBrains/kotlin](https://github.com/JetBrains/kotlin) |
| Material Symbols | The icons | [google/material-design-icons](https://github.com/google/material-design-icons) |

The first model was changed: `app/src/main/assets/u2netp.tflite` is `u2netp.onnx` of [rembg](https://github.com/danielgatis/rembg/releases/tag/v0.0.0) with only its first answer, made smaller (float16) with onnx2tf. Its SHA-256:

- before: `309c8469258dda742793dce0ebea8e6dd393174f89934733ecc8b14c76f4ddd8`
- after: `dae43aa5d0e92adfa0d73b06cb8ade668be828b9677e6487e95d6271f517d943`

The second model was changed too. `app/src/main/assets/junk.tflite` is `weights_mobilenet_v3_small_224_1.0_float_no_top_v2.h5` of [Keras](https://storage.googleapis.com/tensorflow/keras-applications/mobilenet_v3/weights_mobilenet_v3_small_224_1.0_float_no_top_v2.h5), taught twice for WAKit to say "card", "screenshot" or "a photo to keep". Its answer is the middle of the two, and it was made smaller (float16). Its SHA-256:

- before: `002803a73df2ab65425267ee2082d1ec213b6aa9716f19ac1a1ed5361239c5f6`
- after: `2e12d16b5875280ac5e50f1277008dc2fe409caed61dab3e222fa56b08bfb2a5`

It was taught with photos of [Open Images](https://storage.googleapis.com/openimages/web/index.html) (labels by Google, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), photos listed as [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/)), sorted again by eye, and with greetings, memes, ads and phone screens drawn for it, many of them on those photos, with fonts of [Google Fonts](https://github.com/google/fonts) ([OFL](https://openfontlicense.org)). No photo and no font of it is inside WAKit. How it was taught, and the list of the photos, is in [training](training).

# Person cutouts

`cutout.js` removes the background behind people. Everything runs on the device, and photos are never uploaded.

| File | What it is | License |
| --- | --- | --- |
| `model/person.tflite` | [MediaPipe multiclass selfie segmentation](https://developers.google.com/edge/mediapipe/solutions/vision/image_segmenter), 256 × 256, shared with the Android app | Apache 2.0 |
| `litert.js`, `litert_wasm_compat_internal.*` | [LiteRT.js](https://www.npmjs.com/package/@litertjs/core) 2.6.0, bundled | Apache 2.0 |

The steps after the model (second look at the person, island removal, edge refinement) are the same in `cutout.js` and `Cutout.kt`. Keep them in sync.

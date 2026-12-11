# MyVoice Clone AI — Android prototype build

This workflow builds the upstream VoxCPM2 Kotlin/Android example with its native NCNN runtime for Android arm64. It uses GitHub Actions; no Termux or local Android SDK is required.

## Build

Open **Actions → MyVoice Clone AI Android build** and choose **Run workflow**. The workflow also runs when this build definition is changed on `main`.

When the run succeeds, open the run, scroll to **Artifacts**, and download:

`MyVoice-Clone-AI-Android-ARM64-prototype`

The APK is an Android arm64 prototype. It downloads the VoxCPM2 NCNN model separately on first use (about 4.9 GB); model weights are not bundled in the APK. After the model is downloaded, inference is on-device.

## Important prototype scope

The upstream example currently provides model download, CPU/Vulkan selection, text synthesis, playback, progress, cancellation, and WAV export. The VoxCPM2 Kotlin API supports reference-audio voice cloning, but the upstream example screen does not yet expose a voice-sample picker. Therefore this first artifact is a native on-device TTS/runtime build prototype, not yet the finished custom-voice cloning interface. Do not treat a successful compile as proof of Burmese pronunciation or Note 13 4G performance; those require device testing.

## Device target

The APK targets arm64 Android (API 26+). Redmi Note 13 4G is an ARM64 device, but the 2B model may be slow or memory-intensive on its Snapdragon 685 CPU. RAM expansion is not equivalent to physical RAM. Keep adequate free storage for the multi-gigabyte model.

## Upstream components and licenses

- App/runtime: [voxcpm2k](https://github.com/LiYulin-s/voxcpm2k)
- Native inference: [voxcpm2-ncnn](https://github.com/LiYulin-s/voxcpm2-ncnn)
- Model weights: [lyrin/voxpm2-ncnn](https://huggingface.co/lyrin/voxpm2-ncnn)
- Model: [OpenBMB/VoxCPM2](https://huggingface.co/openbmb/VoxCPM2)

The upstream projects include their own license and third-party notices. This repository does not redistribute model weights.

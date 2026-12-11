# My Voice AI — Edge TTS

Android app that connects directly to Microsoft Edge Read Aloud TTS from the phone. No Colab notebook, Cloudflare tunnel, GPU, or user-managed server is required.

## Features
- Burmese voices: Myanmar female and male
- English voices: US female and male
- Generate MP3 and save it to Downloads
- Direct internet connection from Android app

## Important
This uses the unofficial Edge Read Aloud consumer protocol, not the official Azure Speech API. Microsoft may change or restrict the endpoint, and availability can vary by network/region. Internet is required. There is no guaranteed unlimited quota. This app does not clone the user's own voice.

## Build
GitHub Actions → Android APK build → download the My-Voice-AI-debug-apk artifact.

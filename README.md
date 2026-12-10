# My Voice AI

Android app starter for sending a user's own reference voice recording and text to a cloud voice-cloning API.

## App features
- Pick a reference audio file (WAV/MP3 and other audio formats).
- Enter Burmese or English text.
- Send the text and reference audio to a configurable HTTPS API.
- Save returned MP3 audio to Downloads.

## Cloud API contract
The app sends `POST /synthesize` as multipart/form-data:
- `text`: text to speak
- `reference_audio`: voice sample file

The server must return audio bytes with `Content-Type: audio/mpeg`.

**Important:** This repository does not include a hosted inference server. A free, always-on, unlimited GPU service cannot be promised. Configure a real HTTPS inference endpoint in the app before use.

## Build APK
Open GitHub **Actions → Android APK build**, run or wait for the workflow, then download the `My-Voice-AI-debug-apk` artifact.

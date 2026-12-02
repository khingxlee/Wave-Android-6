# Wave

A practice player for speed and pitch. Slow a passage down without mangling the
pitch, shift the key without changing the tempo, loop the four bars you keep
getting wrong, then render the result to a file.

Android, Kotlin, Jetpack Compose (Material 3), Media3.

## Build it on GitHub (no Android SDK needed)

1. Create a new **empty** repository on GitHub. Do not add a README or a
   `.gitignore` when creating it.
2. Upload the contents of this folder so that `settings.gradle.kts` sits at the
   repository root. Either drag the files into the GitHub web uploader, or:

   ```bash
   git init
   git add .
   git commit -m "Wave 0.1.0"
   git branch -M main
   git remote add origin https://github.com/<you>/<repo>.git
   git push -u origin main
   ```

3. Open the **Actions** tab. The `build` workflow runs automatically:
   it executes the DSP unit tests, assembles the debug APK, and uploads
   `wave-debug-apk` as a downloadable artifact.
4. Open the finished run, scroll to **Artifacts**, download `wave-debug-apk`,
   unzip it, and install `app-debug.apk` on an Android 8.0+ phone
   (you will need to allow "install unknown apps" for your file manager).

If the workflow fails: open the failing step, read the first error line, and
check that your repository root really contains `gradle.properties`,
`settings.gradle.kts` and the `app/` folder.

## Build it locally

Requirements: JDK 17 or newer, Android SDK with platform 35 and build-tools,
Gradle 8.9 or newer (8.11.1 recommended), `ANDROID_HOME` pointing at the SDK.

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. Opening the folder in Android
Studio works too: it will offer to create the Gradle wrapper for you.

## What already works

- Library scan through MediaStore, search across title, artist and album.
- Playlists: create, add tracks, play, delete (persisted locally).
- Now Playing: waveform, seek, transport, **speed 0.25×–4×**, **pitch ±24
  semitones**, loop A/B, one-tap reset.
- Background playback and lock-screen controls through a Media3 session.
- Export to mono 16-bit WAV with either **WSOLA** (time domain) or a **phase
  vocoder** (spectral), chosen in Settings or on the export screen.
- 22 JVM unit tests over the DSP: FFT round-trip, resampler ratios, both
  stretchers' length and level behaviour, pitch/speed composition, WAV header.

## What is deliberately not here yet

- Real waveform peak data. The strip is drawn from a per-track seed, so it is
  stable but not measured. Next step is decoding peaks at import.
- Encoders other than WAV (MP3/AAC/FLAC), and stereo export.
- Album artwork, gapless playback, EQ, per-track saved presets.
- A paid tier. There is no paywall, no ads, no account, and no network use.

## How the sound is changed

Speed and pitch are separate because they are built from two primitives.

- **Resampling** changes both pitch and duration, like a tape machine.
- **Time stretching** changes duration only, by cutting frames and re-joining
  them either by waveform similarity (WSOLA) or by rebuilding phase per
  frequency bin (phase vocoder).

So a pitch shift is "stretch by 1/r, then resample by r" — the resample moves the
pitch and the stretch puts the duration back. A speed change is a stretch alone.
`PitchShifter.apply` composes them, and the unit tests pin down the lengths.

## Project layout

```
settings.gradle.kts          Gradle setup, single :app module
build.gradle.kts             plugin versions
app/build.gradle.kts         Android config + dependencies
app/src/main/java/com/wave/player/
  dsp/                       Fft, Resampler, Wsola, PhaseVocoder, PitchShifter, WavWriter
  audio/PcmDecoder.kt        MediaCodec → mono float samples
  data/                      Track, MediaStore scan, playlists, settings
  player/                    PlaybackService (Media3) + PlaybackController
  ui/                        theme, screens, waveform, navigation
app/src/test/java/...        DSP unit tests
.github/workflows/build.yml  tests + APK on every push
music/                       drop your own audio here (not committed)
images/                      drop your own artwork here (not committed)
```

## Legal note

Wave is an independent implementation. Its DSP comes from published algorithms
and its code was written for this project. It contains no code, assets, name or
trade dress from any other app, and it does not bypass anyone's licensing.

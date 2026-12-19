# Tracing Table · 描图台

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

Trace a drawing on paper, a board or a wall in PICO Space Pro passthrough. The controls are in Simplified Chinese. The labels below match the headset.

![Image picker with the bundled ginkgo drawing, rendered offscreen on Android API 35](docs/media/tracing-table-entry.webp)

## Try the ginkgo drawing

1. Start with the built-in drawing or choose **选择图片** for a local or USB file. Android Open with and Share also accept images.
2. Put the paper on a flat surface. Select **标定纸面**, grant spatial data access and slowly look around until the headset detects the plane. If you denied access, select the same button again for system settings. Preview still works without permission.
3. Press **倒计时取点** and hold the open center of the reticle over the **top left** corner as the three seconds expire. Repeat for **top right**, then **bottom left**. All points must lie on one detected plane. Each measured edge must be 2–300 cm long. Retry missed points with **重新取点**.
4. Adjust opacity (0–100%), scale (25–200%, aspect ratio preserved) and rotation (±180°, 1° steps). **隐藏参考图** reveals your pencil lines. Use **重新标定** after moving the paper and **退出** to return to the picker.

Open **校准状态窗** for corner progress and dimensions in centimeters. This second window shares controls with the stage HUD. For an unavailable USB image, reconnect the drive and select **重新读取**, or choose **使用银杏线稿** to return to the sample.

## Check alignment

Print the [100 mm ginkgo square](calibration/ginkgo.svg) at actual size. Mark three corners of the square, leaving the inset ink out of the measurement. Check the edge midpoints and stem with a ruler from the front and side. Lighting, movement and aiming affect the result.

![Synthetic paper corners with the old sphere on the left and the open reticle on the right](docs/media/tracing-table-reticle.webp)

Tracking pauses, poses older than 300 ms, a lost anchor, points outside the updated boundary or an anchor shift over 1 mm clear the overlay. The 1 mm threshold detects stale registration. Physical accuracy needs measurement.

## Build and check

Set JAVA_HOME and ANDROID_HOME for JDK 21 and Android SDK 35 with Build Tools 35.0.0. Run from the repository root. Add `--offline` once the wrapper and dependencies are cached.

PICO Spatial SDK 6.3.4 · `dev.spacepro.tracing` 0.1.2 · API 35 · `arm64-v8a` · Gradle 8.13 · AGP 8.13.2

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:assembleRelease
```

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release-unsigned.apk`

The 2026-12-04 packaging record reports 27 passing JVM tests across six classes and both APKs built. Release signing happens outside this repository. With a connected PICO headset, run `./gradlew :app:connectedDebugAndroidTest` for three image and geometry checks. They skip the spatial UI and sensors. Verify drift, reticle contrast, controller or gaze input, simultaneous windows, permission recovery and USB reconnection on hardware before release.

## Privacy and source

Images decode locally to sRGB, up to 2048 px on the long edge. Only the last document URI can persist if the provider allows it. Shared URIs are temporary. There is no Internet permission, account or analytics. The app and its bundled Geometry.kt come from pico-space-pro-kit at `114d087`.

[Privacy](PRIVACY.md) · [Contributing](CONTRIBUTING.md) · [Chinese implementation notes](README.md#实现与验证) · [Spec](docs/SPEC.md) · [30-minute headset checklist](docs/SOAK_CHECKLIST.md) · [Demo](docs/ROADSHOW.md) · [Artwork](artwork/README.md) · [Store assets](store/README.md)

[MIT © 2026 Boulea7](LICENSE) · [Geometry.kt](THIRD_PARTY_NOTICES.md) · [CI](.github/workflows/ci.yml) · [PICO Plane Detection](https://developer.picoxr.com/document/spatial-sdk/plane-detection/) · [Issues](https://github.com/Boulea7/tracing-table-xr/issues)

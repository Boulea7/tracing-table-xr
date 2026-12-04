# Third-party notices / 第三方声明

This repository is the standalone packaging of **描图台 Tracing Table**
(`dev.spacepro.tracing`, versionName 0.1.2), originally the
`examples/tracing-table` example in the `pico-space-pro-kit` repository at
commit `114d087`.

## Vendored source: `Geometry.kt`

The file

- `app/src/main/kotlin/dev/spacepro/measure/Geometry.kt`

is a verbatim copy of

- `pico-space-pro-kit/examples/spatial-measure/app/src/main/kotlin/dev/spacepro/measure/Geometry.kt`
  at source commit `114d087`,

with only a license/provenance header added. The Kotlin logic and the original
package `dev.spacepro.measure` are unchanged; `app/src/main/kotlin/dev/spacepro/tracing/TraceGeometry.kt`
imports its `V3`, `PlanePatch`, `SurfaceHit`, `distanceMeters` and
`nearestSurfaceHit` declarations. The Gradle `Sync` task that previously pulled
this file from the sibling `../spatial-measure` example has been removed; the
file is now compiled as a normal in-tree source.

That source is distributed under the MIT License:

```
MIT License

Copyright (c) 2026 Boulea7

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

The same MIT license applies to the original application code and the original
artwork in this repository (the ginkgo line art `calibration/ginkgo.svg`,
`artwork/paper.svg`, the pencil render script `artwork/pencil.py` and the
3-layer icon sources). See [LICENSE](LICENSE).

## Binary dependencies

The app builds against the PICO Spatial SDK 6.3.4 Maven artifacts
(`com.pico.spatial:bom:6.3.4` and the `com.pico.spatial.*` modules declared in
`gradle/libs.versions.toml`) and standard AndroidX / Jetpack Compose libraries.
These dependencies are resolved from Google Maven, Maven Central, the Gradle
Plugin Portal and the PICO Volcengine Maven repository at build time; their
source is not vendored here and their licenses remain those of their respective
owners. The built APK contains only the application's own code and resources
plus the libraries packaged by Gradle.

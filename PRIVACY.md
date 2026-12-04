# 描图台 Tracing Table · 隐私政策 / Privacy Policy

**应用**：描图台 Tracing Table（包名 `dev.spacepro.tracing`，开源仓库版本 `versionName 0.1.2` / `versionCode 3`）
**代码许可**：MIT License（Copyright (c) 2026 Boulea7），源码仓库 <https://github.com/Boulea7/tracing-table-xr>

> **国区商店发行信息（由发行方在提交前填写，本开源仓库不代填）**：
> 发行方：Boulea7（开源作者）；联系渠道：公开的 GitHub Issues（不要求提供真实姓名、手机号或邮箱）；政策生效日期：2026-12-04；适龄分级：通用绘画/手工工具，无社区、无发布、无账号、无支付，不收集未成年人数据，具体分级以商店问卷为准。
> 以下数据处理说明与当前源码及构建产物一致；正式签名发行包若改动权限或 SDK，需同步更新本政策。

描图台是一款在 PICO 头显透视空间里把参考图叠到真实纸面、画板或墙面上照着描的工具。本政策说明它如何处理你的图片与空间数据。

## 1. 权限与网络（可核验）

- `app/src/main/AndroidManifest.xml` 只声明一项业务权限：`com.picovr.permission.SPATIAL_DATA`（PICO 空间数据权限）。
- 对当前源码构建的 debug APK 执行 `aapt2 dump permissions`，合并后的权限只有：
  - `com.picovr.permission.SPATIAL_DATA`；
  - `dev.spacepro.tracing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`（Android Gradle/AndroidX 为应用内部动态接收器生成的签名级权限，不是用户授权项）。
- **没有** `INTERNET`、`CAMERA`、`RECORD_AUDIO`、`READ_EXTERNAL_STORAGE`、`WRITE_EXTERNAL_STORAGE` 或媒体读取权限。应用源码中没有 HTTP 客户端、Socket、WebView 网络加载等网络请求代码；应用自身不联网、不包含统计、广告或崩溃上报 SDK。
- `AndroidManifest.xml` 设置 `android:allowBackup="false"`，系统备份不会包含本应用数据。

## 2. 你选择的参考图

- 应用内置一张原创银杏线稿（`calibration/ginkgo.svg` 渲染的 900×900 位图），不选图也可以直接使用。
- 选择自己的图片时，应用调用 Android 系统文件选择器（Storage Access Framework，`ACTION_OPEN_DOCUMENT` / `OpenDocument`，类型 `image/*`）。应用只能读取你在选择器中**当场选定**的那个 `content://` 文档，不扫描、不列举你的文件，也不申请存储权限。
- 图片通过 Android `ImageDecoder` 在头显本机解码为位图，统一转 sRGB，长边最多缩到 2048 像素，用于窗口预览与空间叠加；图片不会被上传、写入任何云端或发送给第三方。
- 从其他应用通过 Android「打开方式」（`ACTION_VIEW`）或「分享」（`ACTION_SEND`）送入的图片，只在本次运行中使用，应用不保存其文档授权。
- 对支持持久读取授权的文档提供方，应用会调用 `takePersistableUriPermission`，并把文档 URI 字符串保存在应用私有 `SharedPreferences`（`reference`，`MODE_PRIVATE`）中，以便下次启动或 U 盘重新接回后「重新读取」上次的图片。更换图片或明确切回内置银杏线稿时，应用会释放旧的持久读取授权（`releasePersistableUriPermission`）并删除保存的 URI。若文档提供方只授予单次读取，应用不保存 URI，仅保留本次会话内的解码位图。
- 如果你在系统文件选择器中选择的是云盘提供方，文件由该云盘应用按其自身政策提供；描图台只在本机读取你选定的文件。

## 3. 空间定位数据

- 只有当你点「标定纸面」并在系统弹窗中授予空间数据权限后，应用才打开混合透视 Stage（`TracePaperStage`，`StageStyle.Mixed`）。
- 应用通过 PICO Spatial SDK 6.3.4 的 `PlaneTrackingManager` 获取系统识别到的平面几何（带索引的平面三角形），通过 `HMDTrackingProvider` 获取头部姿态，用于：准星对中、倒计时依次记录纸张左上角/右上角/左下角三个点、计算纸面坐标系并放置/更新半透明参考图层，以及跟踪失效时撤销过期叠加。
- 应用不调用摄像头取流，不录制、不保存或外传房间影像；它消费的是 PICO 空间服务给出的平面与位姿数据。PICO 系统服务与 PICO Spatial SDK 的数据处理遵循 PICO 官方隐私政策与设备设置。
- 拒绝空间数据权限时，应用仍停留在选图窗口，可以选择/预览图片或使用内置线稿；标定流程不会启动。界面会提示再次点「标定纸面」，并可跳转到本应用的系统设置页由你手动开启权限。你也可以随时在系统设置中关闭该权限，或清除本应用数据。
- 跟踪暂停、头姿超过 300 毫秒未更新、已选平面锚点移除、几何边界不再覆盖标定点或锚点基准变动超过 1 毫米时，应用会清除旧的参考叠加，避免把过期定位当作有效对齐。

## 4. 本机保存的数据与删除方式

- 应用在本机保存的唯一用户相关状态是上一次所选文档的 `content://` URI（仅当提供方支持持久授权），以及运行期的标定/调节状态（透明度、大小、旋转等，不跨会话持久化）。
- 清除本应用数据（系统设置 → 应用 → 描图台 → 存储 → 清除数据）或卸载应用，会删除上述 URI 与全部应用私有数据；这不会删除你原始的照片、图片或 U 盘文件。
- 应用没有账号、没有服务器、没有数据导出或同步功能。

## 5. 第三方与开源

- 应用以 MIT License 开源，其中 `app/src/main/kotlin/dev/spacepro/measure/Geometry.kt` 逐字复用自 `pico-space-pro-kit` 的 `spatial-measure` 示例（提交 `114d087`，同为 MIT，版权人 Boulea7），声明见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。
- 构建时依赖 PICO Spatial SDK 6.3.4 与 AndroidX/Jetpack Compose 等公开库；这些库在构建期从公开 Maven 仓库解析，其运行期行为与许可归各自所有者。

## 6. 未成年人保护

- 描图台是通用绘画/手工创作工具，没有社区、聊天、公开发布、账号或支付功能，不针对未成年人收集个人信息；内置内容为原创银杏线稿与通用绘图能力。
- 商店分级以商店问卷填写结果为准；本应用无社区、无发布、无账号、无支付功能，也不收集任何个人数据。

## 7. 你的权利与联系

- 你可以通过系统设置管理空间数据权限、清除应用数据；原始文件始终由你的文件提供方管理。
- 开源仓库的问题与反馈请通过 GitHub Issues：<https://github.com/Boulea7/tracing-table-xr/issues>（提交 Issue 时请勿附上个人敏感信息）。
- 隐私联系渠道为公开的 GitHub Issues：<https://github.com/Boulea7/tracing-table-xr/issues>；发行方为 Boulea7（开源作者）。请勿在 Issue 中附上个人敏感信息。

## 8. 政策更新

本政策的更新会记录在仓库提交历史与本文件中；商店页面的隐私政策链接应指向与正式签名包一致的版本。

---

# English

**Tracing Table (描图台)** is an open-source (MIT, Copyright (c) 2026 Boulea7) PICO spatial tracing tool (`dev.spacepro.tracing`, versionName 0.1.2) that overlays a reference image on a real paper, drawing board or wall in the headset's passthrough space so you can trace over it. Source: <https://github.com/Boulea7/tracing-table-xr>.

**Publisher and contact:** Boulea7 (open-source author); public GitHub Issues only (no real name, phone or email is requested); effective date 2026-12-04; the store age rating is set in the store questionnaire.

- **Permissions.** The manifest declares only `com.picovr.permission.SPATIAL_DATA`. `aapt2 dump permissions` on the built debug APK shows that permission plus the auto-generated signature-level `dev.spacepro.tracing.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. There is no `INTERNET`, camera, microphone or storage permission, and the app source contains no networking code and no analytics/ads/crash SDK. `allowBackup="false"`.
- **Reference images.** The app ships an original ginkgo line drawing. For your own image it uses the Android system file picker (Storage Access Framework, `ACTION_OPEN_DOCUMENT`, `image/*`) and can read only the single `content://` document you select. The image is decoded on-device with `ImageDecoder` (sRGB, long edge capped at 2048 px) for preview and spatial overlay; it is never uploaded or shared. Images opened via Android View/Share intents are used for that session only. For providers that support it, the app takes a persistable read grant and stores the document URI in app-private `SharedPreferences` so the last image (including a USB drive) can be re-read; replacing the image or choosing the bundled drawing releases the old grant and removes the stored URI.
- **Spatial data.** The spatial stage (`TracePaperStage`, mixed style) opens only after you grant SPATIAL_DATA. The PICO Spatial SDK 6.3.4 supplies indexed plane geometry (`PlaneTrackingManager`) and head pose (`HMDTrackingProvider`), used to aim the open-center reticle and record the paper's top-left, top-right and bottom-left corners on a countdown, then place and update the translucent overlay in metric coordinates. The app does not stream camera frames or record/save room imagery; PICO system services and the SDK operate under PICO's own privacy policy and device settings. Denying the permission keeps the picker available; the app can route you to its system settings to grant it later. Stale poses (>300 ms), removed anchors, uncovered calibration points or a >1 mm baseline shift clear the overlay.
- **Local data and deletion.** The only persistent user-related state is the last selected document URI (when a persistent grant exists). Clearing app data or uninstalling removes it and all app-private state; it never deletes your original files. There is no account, server, sync or export.
- **Third parties.** `app/src/main/kotlin/dev/spacepro/measure/Geometry.kt` is vendored verbatim from the MIT-licensed `pico-space-pro-kit` `spatial-measure` example at commit `114d087` (see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)). PICO Spatial SDK 6.3.4 and AndroidX/Compose libraries are resolved from public Maven repositories at build time.
- **Minors.** A general drawing/craft tool with no community, publishing, account or payment features and no collection of minors' data; the store age rating is set in the store questionnaire.
- **Contact.** Public issues: <https://github.com/Boulea7/tracing-table-xr/issues>; publisher: Boulea7 (open-source author). Please do not post personal data in an issue.

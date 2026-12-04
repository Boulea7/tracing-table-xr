# 描图台 · Tracing Table

把自己的参考图放在真实纸张、画板或墙面上，透过图像描线。调节透明度、大小与旋转，随时隐藏图像查看纸上的笔迹。图片留在头显里。

![描图台选图入口与自带银杏线稿](../../docs/media/tracing-table-entry.webp)

图中是 Android API 35 离屏渲染的正式选图窗口。实体纸面上的位置与精度仍需佩戴头显对照标尺检验。

## 使用

1. 打开描图台。可直接用内置银杏线稿，也可点「选择图片」从系统文件或 U 盘选图。其他应用可以通过 Android「打开方式」或「分享」把图片送进来。
2. 点「标定纸面」，允许读取空间数据后进入 PICO 透视空间。将纸放在头显能够识别的平坦表面上，缓慢环顾。画面中央的准星用四条深浅双色刻线标出命中位置，中心留空，可直接看见纸角。
3. 点「倒计时取点」，在三秒内转头，让准星中心对准纸张左上角并保持。再对准右上角、左下角各取一次。三个角需落在同一块被识别的表面上。没有命中时可以重试。
4. 选「透明度」「大小」或「旋转」调节参考图。角度支持 1° 微调，图片保持原比例。点「隐藏参考图」查看笔迹，点「退出」返回选图窗口。

如果上次选的 U 盘图片暂时读不到，接回 U 盘后点「重新读取」即可找回原图。也可以选另一张图片，或明确选择「使用银杏线稿」。重新进入透视空间后再用纸上的三个角定位。

随附的银杏 SVG 画布为 **100 × 100 毫米**，墨迹略向内缩。按实际尺寸打印后，在纸上标出 100 毫米方框，取框的三个角进行比对。用尺分别检查边中点和叶柄，再从侧面和正面检查是否仍然对齐。桌面移动、房间照明与手动取点都会影响结果。[原尺寸测试图](calibration/ginkgo.svg)

![同一张亮纸与暗纸上的纸角，左侧为旧球体投影示意，右侧为 0.1.1 正式准星的原生离屏绘制](../../docs/media/tracing-table-reticle.webp)

在同一处合成纸角放大后，右侧新版准星保留下方笔画。图中的旧球体按原半径绘制；新版使用正式 Android 绘制代码。

## 实现与验证

| 能力 | 实现及证据 |
| --- | --- |
| 开口准星 | 准星正对当前视线。四条深色外缘、白色内芯的刻线位于 8 毫米的方框内，中心至少留出 3.6 毫米直径让纸角透出。Android 后台测试在亮、暗两种底色上分别核验中心像素和刻线对比度。佩戴时的可辨识距离须在实际房间测量。[准星绘制](app/src/main/kotlin/dev/spacepro/tracing/TraceReticle.kt) |
| 读取参考图 | 系统文件选择器使用 `ACTION_OPEN_DOCUMENT`。Android `ImageDecoder` 处理图片方向、透明通道与尺寸，长边最多解码 2048 像素。支持持久读取授权的提供方可恢复上一次所选文档。外部分享的临时 URI 只供这次使用。 |
| 平面定位 | PICO Spatial SDK 6.3.4 的 `PlaneTrackingManager` 提供带索引的平面三角形，`HMDTrackingProvider` 提供头部朝向。应用直接复用本仓空间尺的有界射线相交代码。坐标使用米，三点依次确定右、上和表面法线。两条边允许 2 厘米至 3 米。[空间尺几何](../spatial-measure/app/src/main/kotlin/dev/spacepro/measure/Geometry.kt) · [PICO 平面检测](https://developer.picoxr.com/document/spatial-sdk/plane-detection/) |
| 叠加与失效 | 参考图通过透明 `AttachmentPanel` 绘制，并固定到标定矩形。宽高适配、中心旋转与裁切均在纸面坐标系完成。跟踪暂停、超过 300 毫秒没有新头姿、已选锚点移除、几何边界不再覆盖标定点，或锚点的位置基准变动超过 1 毫米时，应用清除旧叠加。该阈值用于撤销过期定位；纸面物理精度需要用卷尺实测。[跟踪源码](app/src/main/kotlin/dev/spacepro/tracing/TraceTracking.kt) · [渲染源码](app/src/main/kotlin/dev/spacepro/tracing/TraceScene.kt) |
| 公开素材 | 内置银杏线稿、纸笔图标和 Blender 铅笔模型均为本例原创，依仓库 MIT 许可发布。空间图标源文件与生成步骤可以复用。[素材说明](artwork/README.md) · [许可证](../../LICENSE) |

应用包为 `dev.spacepro.tracing`。最低及目标 Android API 均为 35，仅包含 arm64-v8a 原生库。功能申请 PICO 空间数据权限，选图走 Android 文档授权。APK 未声明互联网、摄像头、麦克风或共享存储读取权限。

从完整仓库的本目录运行以下命令，使用 JDK 21、Android SDK 35 和 Gradle Wrapper。构建会从相邻的 `spatial-measure` 目录编译公用几何文件。

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。JVM 测试覆盖 10 厘米水平、垂直与倾斜纸面，非法取点与恢复，失效清除，水平、垂直和反向表面的图像朝向，以及不同旋转角度的物理宽高。设备测试使用普通 Application 加载同一 APK 的公开合成图和解码器，核验图片打开与分享入口以及 10 厘米几何。它不打开 Activity 或启动传感器。[几何测试](app/src/test/kotlin/dev/spacepro/tracing/TraceGeometryTest.kt) · [渲染测试](app/src/test/kotlin/dev/spacepro/tracing/TraceSceneGeometryTest.kt) · [设备测试](app/src/androidTest/kotlin/dev/spacepro/tracing/TracingDeviceTest.kt)

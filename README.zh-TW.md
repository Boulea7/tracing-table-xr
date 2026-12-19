# 描圖台 · Tracing Table

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

透過 PICO Space Pro 的透視畫面，將參考圖疊在紙張、畫板或牆面上，沿著線條描繪。介面使用簡體中文，下文保留按鈕原文。

![內建銀杏線稿與選圖視窗，使用 Android API 35 離屏算繪](docs/media/tracing-table-entry.webp)

## 用銀杏線稿試描

1. 直接使用內建圖案，或按「选择图片」從裝置或 USB 隨身碟選圖。也能透過 Android 的「開啟方式」或「分享」匯入圖片。
2. 將紙放在平坦的表面上。按「标定纸面」，允許存取空間資料，緩慢環顧四周，讓頭戴裝置偵測平面。拒絕授權後仍能預覽圖片，再按一次可前往系統設定。
3. 按「倒计时取点」，在三秒倒數結束時，讓準星中央的空隙對準**左上角**。再依序對準**右上角、左下角**，各倒數一次。三點須位於同一個偵測到的平面上，兩邊長度均須介於 2 至 300 公分。取點有誤時按「重新取点」。
4. 調整透明度（0–100%）、大小（等比例縮放 25–200%）與旋轉角度（±180°，可微調 1°）。按「隐藏参考图」查看筆跡，移動紙張後按「重新标定」，按「退出」回到選圖視窗。

按「校准状态窗」可在第二個視窗查看取點進度與公分尺寸，調整結果會與透視畫面的控制面板同步。讀不到原圖時，接回隨身碟再按「重新读取」，或改用「使用银杏线稿」。

## 檢查對齊效果

以原尺寸列印[銀杏測試圖](calibration/ginkgo.svg)，以邊長 100 毫米的方框取三個角，留意線稿略往內縮。用尺比對各邊中點與葉柄，再從正面及側面觀察。光線、桌面移動和取點位置都會影響結果。

![合成紙角對照，左側為舊球體，右側為中央留空的準星](docs/media/tracing-table-reticle.webp)

追蹤暫停、頭部姿態超過 300 毫秒未更新、錨點消失、平面範圍不再涵蓋取點，或錨點偏移超過 1 毫米時，程式會清除疊圖。1 毫米是判定定位失效的門檻，實際精度仍須量測。

## 建置與驗證

設定 JAVA_HOME 與 ANDROID_HOME，使用 JDK 21、Android SDK 35 和 Build Tools 35.0.0。在專案根目錄執行下列指令，待 Gradle 與相依套件都已快取後可加上 `--offline`。

PICO Spatial SDK 6.3.4 · `dev.spacepro.tracing` 0.1.2 · API 35 · `arm64-v8a` · Gradle 8.13 · AGP 8.13.2

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:assembleRelease
```

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release-unsigned.apk`

2026-12-04 的封裝紀錄顯示，兩種 APK 均建置成功，6 個測試類別共 27 個 JVM 測試通過。正式版須另外簽署。連接 PICO 裝置後可執行 `./gradlew :app:connectedDebugAndroidTest`，三個裝置測試僅涵蓋圖片與幾何運算。發布前仍須在實機檢查定位漂移、準星辨識度、控制器與凝視操作、雙視窗並用、權限恢復和隨身碟重連。

## 隱私與原始碼

圖片在裝置上解碼為 sRGB，長邊最多 2048 像素。若文件提供者允許，可保留上次所選文件的 URI，分享取得的 URI 僅供當次使用。應用程式無網路權限，無須帳號，也不收集使用資料。應用程式與隨附的 Geometry.kt 源自 pico-space-pro-kit 的 `114d087`。

[隱私權](PRIVACY.md) · [參與開發](CONTRIBUTING.md) · [實作細節](README.md#实现与验证) · [產品規格](docs/SPEC.md) · [30 分鐘實機檢查表](docs/SOAK_CHECKLIST.md) · [展示腳本](docs/ROADSHOW.md) · [圖像素材](artwork/README.md) · [商店素材](store/README.md)

[MIT © 2026 Boulea7](LICENSE) · [Geometry.kt](THIRD_PARTY_NOTICES.md) · [CI](.github/workflows/ci.yml) · [PICO Plane Detection](https://developer.picoxr.com/document/spatial-sdk/plane-detection/) · [Issues](https://github.com/Boulea7/tracing-table-xr/issues)

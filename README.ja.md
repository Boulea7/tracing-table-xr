# Tracing Table · 描图台

[简体中文](README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [Русский](README.ru.md)

PICO Space Pro のパススルー映像で紙やボード、壁に見本を重ね、鉛筆などで線をなぞれます。画面は簡体字中国語のため、以下ではボタン名を原文で示します。

![イチョウの線画を表示した画像選択画面。Android API 35 でオフスクリーン描画](docs/media/tracing-table-entry.webp)

## イチョウの線画をなぞる

1. 付属の線画を使うか、「选择图片」で本体や USB メモリから画像を選びます。Android の「アプリで開く」や「共有」からも読み込めます。
2. 平らな面に紙を置き、「标定纸面」で空間データへのアクセスを許可します。ゆっくり周囲を見回して平面を検出します。許可を断ってもプレビューは使えます。同じボタンをもう一度押すとシステム設定に進めます。
3. 「倒计时取点」を押し、3 秒のカウントダウンが終わる瞬間に照準の中央から紙の**左上**の角が見えるようにします。次に**右上、左下**の順で繰り返します。3 点は検出された同一平面上にあり、縦横とも 2～300 cm の範囲に収まる必要があります。「重新取点」でやり直せます。
4. 不透明度（0～100%）、倍率（縦横比を保って 25～200%）、回転（±180°、1° 刻み）を調整します。「隐藏参考图」で線を確認し、紙を動かしたら「重新标定」で位置を合わせ直します。「退出」で画像選択に戻ります。

「校准状态窗」で別ウィンドウを開くと、取得済みの点の数と寸法（cm）を確認できます。調整値はステージの HUD と同期します。画像が読めなくなったら USB メモリを挿し直して「重新读取」を押すか、「使用银杏线稿」で見本に戻ります。

## 位置ずれを確認する

[イチョウのテスト画像](calibration/ginkgo.svg)を原寸で印刷します。線画は少し内側にあるため、一辺 100 mm の正方形を基準に 3 隅を指定します。各辺の中点と葉柄の位置を定規で測り、正面と横から見比べます。照明や机の移動、照準の合わせ方で結果が変わります。

![合成した紙の角。左は旧版の球体、右は中央が開いた照準](docs/media/tracing-table-reticle.webp)

追跡が止まる、頭部姿勢の更新が 300 ミリ秒を超えて途絶える、アンカーが消える、指定点が平面の範囲から外れる、アンカーが 1 mm を超えてずれるといった場合に重ね合わせを解除します。1 mm は解除の判定値です。実際の精度は実機で測定してください。

## ビルドと検証

JDK 21 と Android SDK 35（Build Tools 35.0.0）を用意し、JAVA_HOME と ANDROID_HOME を設定します。リポジトリのルートで実行してください。Gradle と依存関係がキャッシュ済みなら `--offline` を追加できます。

PICO Spatial SDK 6.3.4 · `dev.spacepro.tracing` 0.1.2 · API 35 · `arm64-v8a` · Gradle 8.13 · AGP 8.13.2

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:assembleRelease
```

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release-unsigned.apk`

2026-12-04 の記録では両方の APK をビルドし、6 クラスの JVM テスト 27 件が通っています。リリース版の署名は別途必要です。PICO を接続して `./gradlew :app:connectedDebugAndroidTest` を実行すると、画像と幾何計算に関する 3 件を検証できます。空間 UI やセンサーは対象外です。公開前に実機でドリフト、照準の視認性、コントローラーと視線による操作、ウィンドウの同時表示、権限の再設定、USB の再接続を確認してください。

## プライバシーとソース

画像は端末内で sRGB にデコードし、長辺は最大 2048 ピクセルです。プロバイダーが許可した場合のみ、最後に選んだ文書の URI を保持します。共有 URI は一時的に使います。インターネット権限、アカウント、利用状況の収集はありません。アプリと同梱の Geometry.kt は pico-space-pro-kit の `114d087` に由来します。

[プライバシー](PRIVACY.md) · [開発への参加](CONTRIBUTING.md) · [実装の詳細](README.md#实现与验证) · [製品仕様](docs/SPEC.md) · [実機での 30 分間の確認手順](docs/SOAK_CHECKLIST.md) · [デモ](docs/ROADSHOW.md) · [アートワーク](artwork/README.md) · [ストア素材](store/README.md)

[MIT © 2026 Boulea7](LICENSE) · [Geometry.kt](THIRD_PARTY_NOTICES.md) · [CI](.github/workflows/ci.yml) · [PICO Plane Detection](https://developer.picoxr.com/document/spatial-sdk/plane-detection/) · [Issues](https://github.com/Boulea7/tracing-table-xr/issues)

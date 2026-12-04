# 商店物料 · Store assets

本目录存放 **描图台 Tracing Table**（`dev.spacepro.tracing`，versionName 0.1.2）
的 PICO Vibe Lab / 国区 PICO 商店提交物料，来自所有者 2026-12-04 准备的
上架材料包，按 [wordspace-xr](https://github.com/Boulea7/wordspace-xr) 的
`store/` 命名约定复制。所有位图的像素尺寸均用 `sips -g pixelWidth -g
pixelHeight` 逐张核验，与 Vibe Lab 规格**完全一致，未做任何缩放或重绘**。

## 清单与映射

| 仓库文件 | 来源材料 | 像素 / 格式 | 用途 |
| --- | --- | --- | --- |
| `icon-1024.png` | `商店图标/平面图标-1024.png` | 1024×1024 PNG，约 0.55 MiB | `vibelab.yaml` 的 `app.icon`（CLI 接受 PNG；网页表单若只收 JPG，可用 `sips -s format jpeg icon-1024.png --out icon-1024.jpg` 转换，源图为不透明平面渲染） |
| `icon-layers/layer-0.png` | `商店图标/图层-0.png` | 1024×1024 PNG | PXRC-Package-R1001 三层 3D 图标源层，与 `app/src/main/res/drawable-nodpi/icon_3d_layer_0.png` 字节一致 |
| `icon-layers/layer-1.png` | `商店图标/图层-1.png` | 1024×1024 PNG | 同上，对应 `icon_3d_layer_1.png` |
| `icon-layers/layer-2.png` | `商店图标/图层-2.png` | 1024×1024 PNG | 同上，对应 `icon_3d_layer_2.png` |
| `poster-2560x1440.jpg` | `海报/宽幅-2560x1440.jpg` | 2560×1440 JPG，约 163 KiB | `app.landscape` 宽海报（必填）：左侧品牌名与一句话，右侧图标主视觉 |
| `square-poster-1024.jpg` | `海报/方形-1024x1024.jpg` | 1024×1024 JPG，约 67 KiB | PICO Space Program 方海报（检查器按 `square*poster*` 命名自动核验） |
| `detail-1.jpg` | `详情图/01-选择参考图.jpg` | 2560×1440 JPG，约 197 KiB | 详情图 1：选择参考图（选图窗口 / 内置银杏） |
| `detail-2.jpg` | `详情图/02-三角标定.jpg` | 2560×1440 JPG，约 210 KiB | 详情图 2：三点三角标定 |
| `detail-3.jpg` | `详情图/03-调节叠图.jpg` | 2560×1440 JPG，约 198 KiB | 详情图 3：透明度 / 大小 / 旋转调节 |
| `detail-4.jpg` | `详情图/04-空间权限说明.jpg` | 2560×1440 JPG，约 224 KiB | 详情图 4：空间数据权限说明 |
| `detail-5.jpg` | `详情图/05-亮暗纸角.jpg` | 2560×1440 JPG，约 208 KiB | 详情图 5：亮纸 / 暗纸上的开口准星渲染对比；画面已明确标注为合成纸样，**不是真机截图** |

`vibelab.yaml` 注册全部 5 张详情图（规则上限 7 张、下限 1 张）。

## 事实边界

- `detail-1`～`detail-4` 是所有者准备的商店详情图；`detail-5` 是同一正式准星
  绘制代码在 Android 离屏渲染下的合成对比（旧球体投影示意 vs 0.1.1 起的
  正式双色开口准星），与仓库 `docs/media/tracing-table-reticle.webp` 同源叙事。
- 真实 PICO Space Pro 透视画面、实体纸面对齐误差、漂移与佩戴时准星可辨识
  距离，仍需用最终签名发行包在实体纸环境复验；所有者计划在获准、清空身份
  标识的实体纸环境补拍一张真实取点图，再决定是否替换或增补详情图。
- 本目录不含任何签名密钥；release 签名由仓库外脚本在提交前处理。

## 发行方待填（不在本仓库代造）

以下字段来自所有者的上架准备文档，提交国区商店前由发行方填写并核对：
运营主体与发行权、开发者组织、真实客服 / 隐私邮箱、公开 HTTPS 隐私政策 URL、
生效日期、适龄说明；最终签名 APK 的 SHA-256 与版本（当前源码为
`versionName 0.1.2` / `versionCode 3`，本地构建仅 debug 签名与 unsigned release）；
国区 Space Pro / Swan 设备项与资质字段。仓库根 [PRIVACY.md](../PRIVACY.md)
中以 `{{发行主体}}`、`{{隐私联系邮箱}}`、`{{生效日期}}`、`{{适龄分级}}`
保留这些占位。

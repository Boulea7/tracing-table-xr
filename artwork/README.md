# 描图台图标

纸张、两个定位角和笔迹来自可编辑的 SVG。翡翠色六棱铅笔用 Blender 建模，正交相机与两盏柔光灯分别照亮漆面、木芯和金属笔尾。所有素材使用本仓库的 MIT 许可。[纸层](paper.svg) · [铅笔模型](pencil.py) · [许可证](../../../LICENSE)

安装 Python 3、Inkscape、Blender 和 PICO CLI 后，从应用目录运行以下命令。

```sh
python3 artwork/render_icon.py
```

脚本在 CPU 上用一个线程渲染铅笔。PICO 官方工具负责生成三层 1024 像素资源、配套距离场，以及普通启动器图标。可用 `PICO_CLI` 指定本机的可执行文件。[PICO 图标设计](https://developer-cn.picoxr.com/document/spatial-design/app-icon/)

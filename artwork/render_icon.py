"""Render the icon layers and let PICO generate its distance fields and launcher PNG."""

import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET


HERE = Path(__file__).resolve().parent
RESOURCES = HERE.parent / "app/src/main/res"
SVG = "http://www.w3.org/2000/svg"


def render_paper(layer, output):
    ET.register_namespace("", SVG)
    tree = ET.parse(HERE / "paper.svg")
    for group in tree.getroot().findall(f"{{{SVG}}}g"):
        if group.get("id") != layer:
            tree.getroot().remove(group)
    svg = output.with_suffix(".svg")
    tree.write(svg, encoding="utf-8")
    subprocess.run(["inkscape", str(svg), "--export-area-page", "--export-background-opacity=0",
                    f"--export-filename={output}"], check=True)


def main():
    with tempfile.TemporaryDirectory(prefix="tracing-icon-") as tmp:
        work = Path(tmp)
        layers = [work / f"{name}.png" for name in ("surface", "paper", "pencil")]
        render_paper("surface", layers[0])
        render_paper("paper", layers[1])
        subprocess.run(["blender", "--background", "--factory-startup", "--threads", "1",
                        "--python-exit-code", "1", "--python", str(HERE / "pencil.py"),
                        "--", str(layers[2])], check=True)

        # The generator also writes a manifest. Isolate it from the application's manifest.
        module = work / "app"
        android = module / "src/main"
        android.mkdir(parents=True)
        (work / "settings.gradle.kts").write_text('rootProject.name = "TracingIcon"\ninclude(":app")\n')
        (module / "build.gradle.kts").write_text('plugins { id("com.android.application") }\n')
        (android / "AndroidManifest.xml").write_text(
            '<manifest xmlns:android="http://schemas.android.com/apk/res/android"><application/></manifest>\n'
        )
        cmd = [os.environ.get("PICO_CLI", "pico-cli"), "project", "icon", "create",
               "--dir", str(work), "--target-module", ":app"]
        for image in layers:
            cmd.extend(["--image", str(image)])
        # PICO's Java helper uses JNA. Newer JDKs report a partial export when it emits access warnings.
        tool_env = os.environ.copy()
        tool_env["JAVA_TOOL_OPTIONS"] = (
            tool_env.get("JAVA_TOOL_OPTIONS", "") + " --enable-native-access=ALL-UNNAMED"
        ).strip()
        subprocess.run(cmd, check=True, env=tool_env)

        output = android / "res"
        for group in ("layer", "sdf"):
            for index in range(3):
                name = f"icon_3d_{group}_{index}.png"
                target = RESOURCES / "drawable-nodpi" / name
                target.parent.mkdir(parents=True, exist_ok=True)
                shutil.copyfile(output / "drawable" / name, target)
        for name in ("values/drawables_3d.xml", "mipmap-xxxhdpi/ic_spatial_launcher.png"):
            target = RESOURCES / name
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(output / name, target)


if __name__ == "__main__":
    main()

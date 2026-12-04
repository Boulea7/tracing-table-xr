"""Generate the Android drawable from the original, physically sized reference SVG."""
from pathlib import Path
from xml.etree import ElementTree

root = Path(__file__).resolve().parents[1]
svg = ElementTree.parse(root / "calibration" / "ginkgo.svg")
android = "http://schemas.android.com/apk/res/android"
ElementTree.register_namespace("android", android)


def attributes(**values):
    return {f"{{{android}}}{key}": value for key, value in values.items()}


drawable = ElementTree.Element("vector", attributes(
    width="500dp", height="500dp", viewportWidth="500", viewportHeight="500"
))
for group in svg.findall("{*}g"):
    for path in group.findall("{*}path"):
        ElementTree.SubElement(drawable, "path", attributes(
            pathData=path.attrib["d"], strokeColor=group.attrib["stroke"],
            strokeWidth=group.attrib["stroke-width"], strokeLineCap="round",
            strokeLineJoin="round", fillColor="@android:color/transparent"
        ))

target = root / "app/src/main/res/drawable/calibration_leaf.xml"
target.parent.mkdir(parents=True, exist_ok=True)
ElementTree.indent(drawable)
target.write_text(ElementTree.tostring(drawable, encoding="unicode") + "\n")

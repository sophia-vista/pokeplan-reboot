import ast
import csv
from pathlib import Path
import re
import subprocess
import sys


ROOT = Path(__file__).resolve().parents[2]
TEST_PATH = re.compile(r"[^/]+/src/(?:commonTest|jvmTest|test)/.*\.kt$")
METHOD = re.compile(r"@Test\b(?:\([^\n]*?\))?\s*(?:@\w+(?:\([^\n]*?\))?\s*)*(?:public |internal |suspend )*fun\s+(\w+|\x60[^\x60]+\x60)")


def layer(path, source):
    if "ImageComposeScene" in source:
        kind = "desktop UI integration"
    elif "RobolectricTestRunner" in source:
        kind = "Robolectric integration"
    elif path.parts[0] == "androidApp":
        kind = "Android host"
    elif re.search(r'SourceScan|File\("src/|Assets?Test|GoldenVector|FixtureTest|ManifestTest|UpdatePatchTest', source):
        kind = "fixture or source contract"
    elif path.parts[0] == "data":
        kind = "data integration" if re.search(r"Sqlite|SQLite|Database|DataStore|[Ff]ile\(", source) else "data rules"
    elif "GameStore(" in source or "MemoryStorage(" in source:
        kind = "store integration"
    elif path.parts[0] == "integrations-core":
        kind = "provider rules"
    else:
        kind = "unit"
    return kind + (" + HTTP contract" if "MockEngine" in source else "")


def inventory():
    config = (ROOT / "composeApp/build.gradle.kts").read_text()
    detailed = config.split("val detailedChecks = listOf(")[1].split(")")[0]
    deferred = {"app.pokeplan.ui." + name for name in re.findall(r'"([\w.]+Test)"', detailed)}
    paths = subprocess.check_output(["git", "ls-files", "-z"], cwd=ROOT, text=True).split("\0")
    for name in paths:
        path = Path(name)
        if TEST_PATH.fullmatch(name):
            source = (ROOT / path).read_text().replace("@kotlin.test.Test", "@Test")
            methods = METHOD.findall(source)
            if len(methods) != len(re.findall(r'(?<!")@Test\b(?!")', source)):
                raise ValueError(f"Check annotation parsing in {path}")
            package = re.search(r"package ([\w.]+)", source)[1]
            tier = "release"
            if package + "." + path.stem in deferred:
                tier = "change"
            if path.stem in ("ScreenshotTest", "TrapReelTest"):
                tier = "full"
            if re.search("POKEPLAN_WRITE_FIXTURES|POKELIFE_PATCH_PROBE", source):
                tier += " + optional probe"
            feature = re.sub(r"(?<=[a-z])(?=[A-Z])", " ", path.stem.removesuffix("Test"))
            yield [path.parts[0], name, path.parts[2], feature, layer(path, source) if methods else "support",
                   tier if methods else "support", " | ".join(methods)]
        elif re.fullmatch(r"tools/.*/test_.*\.py", name):
            tree = ast.parse((ROOT / path).read_text())
            methods = [n.name for n in ast.walk(tree) if isinstance(n, ast.FunctionDef) and n.name.startswith("test_")]
            yield ["tools", name, "Python", path.stem, "tool contract" if methods else "support",
                   "release" if methods else "reporting", " | ".join(methods)]


if __name__ == "__main__":
    writer = csv.writer(sys.stdout, lineterminator="\n")
    writer.writerow(["Module", "File", "Source set", "Feature", "Test layer (inferred)", "Tier", "Test methods or entry points"])
    writer.writerows(inventory())

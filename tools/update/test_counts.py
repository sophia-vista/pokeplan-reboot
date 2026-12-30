from pathlib import Path
from xml.etree import ElementTree


def report():
    suites = []
    for path in Path(".").glob("*/build/test-results/*/TEST-*.xml"):
        if path.parent.name in ("jvmTest", "testDebugUnitTest"):
            suites.append(ElementTree.parse(path).getroot().attrib)
    for key in ("tests", "failures", "errors", "skipped"):
        print(key, sum(int(s.get(key, 0)) for s in suites))
    for suite in sorted(suites, key=lambda s: float(s["time"]), reverse=True)[:10]:
        print(suite["name"], suite["time"], "seconds")


if __name__ == "__main__":
    report()

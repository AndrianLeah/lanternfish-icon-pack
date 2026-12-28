"""Gives a crash report its places back: a release's own say where in the shrunk code it was, and the mapping of that release
says which class, function and line of the source that is. Prints the report with them; the rest stays as it is.

    python -I tools/read_report.py report.txt      a file with the report, as an issue or a message has it
    python -I tools/read_report.py < report.txt    or what comes in

Without --mapping it is the one kept for the report's version in build/mappings, as <version>.txt.gz.
"""
import argparse
import gzip
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REPO = "AndrianLeah/lanternfish-icon-pack"
KEPT = ROOT / "build/mappings"
# The report writes a line shorter than Java does, and the tool reads only Java's.
AS_JAVA = [(r"^at ([^ ():]+\.[^ ():]+):(\d+)$", r"at \1(SourceFile:\2)"),
           (r"^at ([^ ():]+\.[^ ():]+):native$", r"at \1(Native Method)"),
           (r"^at ([^ ():]+\.[^ ():]+)$", r"at \1(Unknown Source)"),
           (r"^wrapped in ", "wrapped in: ")]


def version_of(report: str) -> str:
    """The version names a file below: nothing but a version will do."""
    found = re.search(r"^Lanternfish Icon Pack (\d+\.\d+\.\d+)$", report, re.M)
    if not found:
        raise SystemExit("This is not a report: no line says which Lanternfish Icon Pack it is of")
    return found[1]


def kept_mapping(version: str) -> Path:
    mapping = KEPT / f"{version}.txt.gz"
    if not mapping.is_file():
        KEPT.mkdir(parents=True, exist_ok=True)
        raise SystemExit(f"No mapping of Lanternfish Icon Pack {version} yet. A release has its own:\n"
                         f"gh release download v{version} --repo {REPO} --pattern lanternfish-icon-pack-mapping.txt.gz --output \"{mapping}\"")
    return mapping


def r8() -> Path | None:
    """The R8 that builds the pack, where Gradle keeps it: it knows every form of mapping it writes."""
    agp = re.search(r'^agp = "(.+)"', (ROOT / "gradle/libs.versions.toml").read_text(encoding="utf-8"), re.M)[1]
    gradle = Path(os.environ.get("GRADLE_USER_HOME") or Path.home() / ".gradle")
    return next(gradle.glob(f"caches/modules-2/files-2.1/com.android.tools.build/builder/{agp}/*/builder-{agp}.jar"), None)


def read(report: str, mapping: Path) -> str:
    """The report with the places of the source, by the mapping, packed or not."""
    jar = r8()
    if not jar:
        raise SystemExit("Nothing to read a mapping with: build the pack once")
    java = Path(os.environ["JAVA_HOME"], "bin", "java") if os.environ.get("JAVA_HOME") else "java"
    for ours, javas in AS_JAVA:
        report = re.sub(ours, javas, report, flags=re.M)
    with tempfile.TemporaryDirectory() as folder:
        shrunk, plain = Path(folder, "report.txt"), Path(folder, "mapping.txt")
        shrunk.write_text(report, encoding="utf-8", newline="\n")
        packed = Path(mapping).read_bytes()
        plain.write_bytes(gzip.decompress(packed) if packed.startswith(b"\x1f\x8b") else packed)
        done = subprocess.run([java, "-Dstdout.encoding=UTF-8", "-cp", jar, "com.android.tools.r8.retrace.Retrace", "--quiet", plain, shrunk],
                              capture_output=True, encoding="utf-8")
    if done.returncode:
        raise SystemExit(f"The mapping could not be read: {done.stderr.strip()}")
    return re.sub(r"^wrapped in: ", "wrapped in ", done.stdout, flags=re.M)


def main(arguments: list | None = None) -> None:
    parser = argparse.ArgumentParser(description=__doc__.split("\n\n")[0])
    parser.add_argument("report", nargs="?", type=Path, help="a file with the report (default: what comes in)")
    parser.add_argument("--mapping", type=Path, help="the mapping of the build that crashed, packed or not")
    given = parser.parse_args(arguments)
    report = given.report.read_text(encoding="utf-8-sig") if given.report else sys.stdin.read()
    version = version_of(report)
    sys.stdout.write(read(report, given.mapping or kept_mapping(version)))


if __name__ == "__main__":
    for stream in (sys.stdin, sys.stdout):
        stream.reconfigure(encoding="utf-8")
    main()

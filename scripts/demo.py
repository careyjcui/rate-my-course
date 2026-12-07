"""Generate or launch the full-catalogue presentation from any checkout."""
import argparse
import os
import subprocess
import sys
from pathlib import Path

from demo_reviews import INTERACTIVE_PROFILE, KIND, PREVIEW, REPORT, ROOT, main as generate, read_json

DATA = Path("target/demo-2026-27")
SNAPSHOT = Path(__file__).resolve().with_name("fixtures") / "catalogue-2026-27.json.gz"


def launch():
    directory = ROOT / DATA
    if not (directory / PREVIEW).is_file() or not (directory / REPORT).is_file():
        raise ValueError("Prepare the presentation first with: python scripts/demo.py generate")
    report = read_json(directory / REPORT)
    if report.get("kind") != KIND or report.get("v1Preview") is not True:
        raise ValueError("The selected directory does not contain a generated application preview.")
    wrapper = ROOT / ("mvnw.cmd" if os.name == "nt" else "mvnw")
    return subprocess.run([
        str(wrapper), "-q", "compile", "exec:java", "-Dexec.mainClass=ratemycourse.app.Main",
        "-Dreviews.synthetic=true", f"-Dprofile.id={INTERACTIVE_PROFILE}",
        f"-Dreviews.path={DATA.as_posix()}/{PREVIEW}",
        f"-Dsavedcourses.path={DATA.as_posix()}/saved-courses.json",
    ], cwd=ROOT).returncode


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("generate", "launch"))
    args = parser.parse_args()
    if args.action == "generate":
        generate(["--snapshot", str(SNAPSHOT), "--output", str(ROOT / DATA), "--seed", "207", "--preview-v1"])
        return 0
    try:
        return launch()
    except (OSError, ValueError) as problem:
        parser.exit(1, f"Demo launch stopped: {problem}\n")


if __name__ == "__main__":
    sys.exit(main())

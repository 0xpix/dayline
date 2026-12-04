#!/usr/bin/env python3
from __future__ import annotations

from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
GRADLE = ROOT / "app" / "build.gradle.kts"
README = ROOT / "README.md"
CHANGELOG = ROOT / "CHANGELOG.md"
VALIDATION = ROOT / "VALIDATION.md"
RELEASES = ROOT / "docs" / "releases"

VERSION_RE = re.compile(r"^(\d+)\.(\d+)\.(\d+)$")


def beta_code(version: str) -> int:
    match = VERSION_RE.fullmatch(version)
    if not match:
        raise SystemExit("Version must look like MAJOR.MINOR.PATCH, e.g. 0.17.1")
    major, minor, patch = map(int, match.groups())
    return major * 1_000_000 + minor * 100 + patch


def next_version(previous: str, kind: str) -> str:
    major, minor, patch = map(int, previous.split("."))
    if kind == "major":
        return f"{major + 1}.0.0"
    if kind == "minor":
        return f"{major}.{minor + 1}.0"
    if kind == "patch":
        return f"{major}.{minor}.{patch + 1}"
    raise ValueError(kind)


def replace_once(text: str, pattern: str, replacement: str, label: str) -> str:
    updated, count = re.subn(
        pattern,
        replacement,
        text,
        count=1,
        flags=re.MULTILINE | re.DOTALL,
    )
    if count != 1:
        raise SystemExit(f"Could not update {label}")
    return updated


def main() -> None:
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python3 scripts/bump_beta.py patch|minor|major|0.22.0")

    gradle = GRADLE.read_text(encoding="utf-8")
    match = re.search(r'create\("beta"\)\s*\{.*?versionName\s*=\s*"([0-9]+\.[0-9]+\.[0-9]+)"', gradle, re.DOTALL)
    if not match:
        raise SystemExit("Could not read the previous beta version")
    previous = match.group(1)
    argument = sys.argv[1].removeprefix("v").removesuffix(".beta")
    version = next_version(previous, argument) if argument in ("patch", "minor", "major") else argument
    code = beta_code(version)
    if code <= beta_code(previous):
        raise SystemExit("Beta version must increase")
    old = tuple(map(int, previous.split(".")))
    new = tuple(map(int, version.split(".")))
    kind = "major" if old[0] != new[0] else "minor" if old[1] != new[1] else "patch"
    if (kind == "major" and new[1:] != (0, 0)) or (kind == "minor" and new[2] != 0):
        raise SystemExit("Major/minor bumps must reset lower version components")
    tag = f"v{version}.beta"
    gradle = replace_once(
        gradle,
        r"(create\(\"beta\"\)\s*\{.*?versionCode\s*=\s*)\d+",
        rf"\g<1>{code}",
        "beta versionCode",
    )
    gradle = replace_once(
        gradle,
        r"(create\(\"beta\"\)\s*\{.*?versionName\s*=\s*\")[^\"]+(\")",
        rf"\g<1>{version}\g<2>",
        "beta versionName",
    )
    GRADLE.write_text(gradle, encoding="utf-8")

    readme = README.read_text(encoding="utf-8")
    readme = re.sub(r"v\d+\.\d+\.\d+\.beta", tag, readme)
    readme = re.sub(r"\| \*\*Android versionCode\*\* \| `\d+` \|", f"| **Android versionCode** | `{code}` |", readme)
    README.write_text(readme, encoding="utf-8")

    validation = VALIDATION.read_text(encoding="utf-8")
    validation = validation.replace(f"v{previous}.beta", tag).replace(f"versionCode {beta_code(previous)}", f"versionCode {code}")
    validation = validation.replace(f"/ {beta_code(previous)}**", f"/ {code}**")
    VALIDATION.write_text(validation, encoding="utf-8")

    changelog = CHANGELOG.read_text(encoding="utf-8")
    heading = f"## {version}.beta — Reliability\n"
    if heading not in changelog:
        changelog = changelog.replace(
            "# Changelog\n",
            "# Changelog\n\n"
            + heading
            + "\n### Added\n- Reliability work in progress.\n"
            + "\n### Changed\n- Beta release preparation.\n"
            + "\n### Fixed\n- Bumped beta versionCode to **"
            + str(code)
            + f"** and beta versionName to `{version}.beta`.\n",
            1,
        )
        CHANGELOG.write_text(changelog, encoding="utf-8")

    RELEASES.mkdir(parents=True, exist_ok=True)
    release_file = RELEASES / f"{tag}.md"
    if not release_file.exists():
        release_file.write_text(
            f"<!-- release-type: {kind} -->\n\n"
            "## Added\n- Describe new features, or write None.\n\n"
            "## Changed\n- Internal release hardening.\n\n"
            "## Fixed\n- Stability fixes for this beta.\n",
            encoding="utf-8",
        )

    print(f"Prepared {tag} / versionCode {code} ({kind}). Complete the release notes before pushing.")


if __name__ == "__main__":
    main()

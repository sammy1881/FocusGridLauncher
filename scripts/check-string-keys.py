#!/usr/bin/env python3
"""Check that named Android string resources exist in every supported locale."""

from pathlib import Path
import sys
import xml.etree.ElementTree as ET


REPO_ROOT = Path(__file__).resolve().parents[1]
RESOURCE_ROOT = REPO_ROOT / "app" / "src" / "main" / "res"
LOCALES = (
    "values",
    "values-el",
    "values-es",
    "values-fi",
    "values-it",
    "values-pt-rBR",
)
RESOURCE_TAGS = {"string", "plurals", "string-array", "integer-array", "array"}


def resource_keys(directory: str) -> set[tuple[str, str]]:
    values_dir = RESOURCE_ROOT / directory
    keys: set[tuple[str, str]] = set()
    for xml_file in sorted(values_dir.glob("*.xml")):
        try:
            root = ET.parse(xml_file).getroot()
        except ET.ParseError as error:
            raise ValueError(f"{xml_file.relative_to(REPO_ROOT)}: {error}") from error
        for child in root:
            if child.tag in RESOURCE_TAGS:
                name = child.attrib.get("name")
                if name:
                    keys.add((child.tag, name))
    return keys


def main() -> int:
    baseline = resource_keys(LOCALES[0])
    failed = False
    for locale in LOCALES[1:]:
        current = resource_keys(locale)
        missing = sorted(baseline - current)
        extra = sorted(current - baseline)
        if missing or extra:
            failed = True
            print(f"{locale}: resource keys differ from values")
            for kind, name in missing:
                print(f"  missing {kind}: {name}")
            for kind, name in extra:
                print(f"  only here {kind}: {name}")

    if failed:
        return 1
    print(f"All named string resources match across {len(LOCALES)} locales.")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except (OSError, ValueError) as error:
        print(error, file=sys.stderr)
        sys.exit(2)

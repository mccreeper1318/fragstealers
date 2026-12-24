"""Version and package checks shared by CI and the release workflow."""
import argparse
import hashlib
import os
from pathlib import Path
import re
import shutil
import zipfile

TAG_PATTERN = re.compile(
    r"(?:v\.?)?(?P<base>(?P<mc>\d+\.\d+(?:\.\d+)?)-"
    r"(?:\d+|\d+\.\d+\.\d+))(?P<suffix>-[0-9A-Za-z]+(?:\.[0-9A-Za-z]+)*)?"
)
PROJECT_PATTERN = re.compile(r'(?m)^([ \t]*version[ \t]*=[ \t]*)"([^"]+)"[ \t]*$')
PAPER_PATTERN = re.compile(r'(?m)^[ \t]*(compileOnly|testImplementation)\("io\.papermc\.paper:paper-api:([^"]+)"\)')


def parse_tag(tag):
    match = TAG_PATTERN.fullmatch(tag)
    if not match:
        raise ValueError(f"Invalid FragStealers release tag: {tag!r}. "
                         "Expected e.g. 26.4.1-1.2.1-beta.1 or 26.2-7-rc.1.")
    base, mc, suffix = match.group("base", "mc", "suffix")
    return base + (suffix or ""), base, mc, suffix is not None


def project_version(gradle):
    matches = list(PROJECT_PATTERN.finditer(gradle))
    if len(matches) != 1:
        raise ValueError("Expected exactly one literal Gradle project version.")
    return matches[0].group(2)


def modern_target(mc):
    # Historical versions predate the stable-artifact requirement in #59.
    # Keep their existing release/rebuild behavior, including legacy pins.
    return tuple(map(int, mc.split(".")[:2])) >= (26, 4)


def validate_release(tag, release_is_prerelease, gradle):
    version, base, mc, prerelease = parse_tag(tag)
    if prerelease != release_is_prerelease:
        raise ValueError("The tag version and GitHub release type do not match.")
    if project_version(gradle) != base:
        raise ValueError(f"Release tag base {base} does not match the Gradle project version.")
    if not prerelease and modern_target(mc):
        pins = PAPER_PATTERN.findall(gradle)
        stable = re.compile(re.escape(mc) + r"\.build\.\d+-stable")
        if (len(pins) != 2 or {kind for kind, _ in pins} != {"compileOnly", "testImplementation"}
                or len({pin for _, pin in pins}) != 1
                or not all(stable.fullmatch(pin) for _, pin in pins)):
            raise ValueError("Stable publication requires matching explicit stable Paper API "
                             "pins for compile and test. Use a prerelease tag on a beta API.")
    return version, base, prerelease


def apply_version(path, version):
    gradle = path.read_text(encoding="utf-8")
    project_version(gradle)  # refuse ambiguous source metadata
    path.write_text(PROJECT_PATTERN.sub(lambda m: f'{m.group(1)}"{version}"', gradle, count=1),
                    encoding="utf-8")
    if project_version(path.read_text(encoding="utf-8")) != version:
        raise ValueError("Failed to apply the requested Gradle version.")


def metadata_value(yml, key):
    match = re.search(r"(?m)^[ \t]*" + re.escape(key) + r":\s*['\"]?([^'\"\s]+)['\"]?\s*$", yml)
    if not match:
        raise ValueError(f"Missing {key} in plugin.yml.")
    return match.group(1)


def stage_package(version, root=Path(".")):
    normalized, _, mc, _ = parse_tag(version)
    if version != normalized:
        raise ValueError("Package version must not include a tag prefix.")
    name = f"FragStealers-{version}.jar"
    source = root / "build" / "libs" / name
    with zipfile.ZipFile(source) as archive:
        for required in ("plugin.yml", "config.yml"):
            if required not in archive.namelist():
                raise ValueError(f"The built JAR does not contain {required}.")
        yml = archive.read("plugin.yml").decode("utf-8")
        if metadata_value(yml, "version") != version:
            raise ValueError("plugin.yml version does not match the package version.")
        if modern_target(mc) and metadata_value(yml, "api-version") != mc:
            raise ValueError(f"plugin.yml api-version must match the Minecraft target {mc}.")
    directory = root / "build" / "release"
    directory.mkdir(parents=True, exist_ok=True)
    jar = directory / name
    shutil.copyfile(source, jar)
    checksum = directory / f"{name}.sha256"
    checksum.write_text(f"{hashlib.sha256(jar.read_bytes()).hexdigest()}  {name}\n",
                        encoding="utf-8")
    return jar, checksum


def write_output(**values):
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        for key, value in values.items():
            output.write(f"{key}={value}\n")
            print(f"{key}={value}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("base")
    parse = sub.add_parser("parse")
    parse.add_argument("tag")
    plan = sub.add_parser("plan")
    plan.add_argument("tag")
    plan.add_argument("release_is_prerelease", choices=("true", "false"))
    apply = sub.add_parser("apply")
    apply.add_argument("version")
    stage = sub.add_parser("stage")
    stage.add_argument("version")
    args = parser.parse_args()
    gradle = Path("build.gradle.kts")
    try:
        if args.command == "base":
            print(project_version(gradle.read_text(encoding="utf-8")))
        elif args.command == "parse":
            parse_tag(args.tag)
        elif args.command == "plan":
            version, base, prerelease = validate_release(
                args.tag, args.release_is_prerelease == "true", gradle.read_text(encoding="utf-8"))
            write_output(version=version, base_version=base, prerelease=str(prerelease).lower())
        elif args.command == "apply":
            parse_tag(args.version)
            apply_version(gradle, args.version)
        elif args.command == "stage":
            jar, checksum = stage_package(args.version)
            write_output(jar=jar, checksum=checksum)
    except (ValueError, OSError, zipfile.BadZipFile) as error:
        parser.exit(1, f"{error}\n")


if __name__ == "__main__":
    main()

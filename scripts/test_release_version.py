import hashlib
from pathlib import Path
import tempfile
import unittest
import zipfile

from release_version import apply_version, parse_tag, project_version, stage_package, validate_release


def gradle(base="26.4.1-1.2.1", compile_pin="26.4.1.build.88-beta", test_pin=None):
    return (
        f'version = "{base}"\n'
        'dependencies {\n'
        f'    compileOnly("io.papermc.paper:paper-api:{compile_pin}")\n'
        f'    testImplementation("io.papermc.paper:paper-api:{test_pin or compile_pin}")\n'
        '}\n'
    )


class ReleaseVersionTest(unittest.TestCase):
    def test_patch_version_prerelease_and_prefixes(self):
        for prefix in ("", "v", "v."):
            for suffix in ("-beta.1", "-rc.2"):
                with self.subTest(prefix=prefix, suffix=suffix):
                    tag = prefix + "26.4.1-1.2.1" + suffix
                    self.assertEqual(("26.4.1-1.2.1" + suffix, "26.4.1-1.2.1", True),
                                     validate_release(tag, True, gradle()))

    def test_stable_patch_tag_requires_stable_compile_and_test_pins(self):
        pin = "26.4.1.build.99-stable"
        self.assertEqual(("26.4.1-1.2.1", "26.4.1-1.2.1", False),
                         validate_release("26.4.1-1.2.1", False, gradle(compile_pin=pin)))
        for source in (gradle(), gradle(compile_pin=pin, test_pin="26.4.1.build.88-beta"),
                       gradle(compile_pin="26.4.build.99-stable"),
                       gradle(compile_pin=pin, test_pin="26.4.1.build.100-stable"),
                       'version = "26.4.1-1.2.1"\n'):
            with self.subTest(source=source), self.assertRaisesRegex(ValueError, "Stable publication"):
                validate_release("26.4.1-1.2.1", False, source)

    def test_two_component_and_legacy_tags(self):
        for base, pin in (("26.3-1.2.0", "26.3.build.178-stable"),
                          ("26.2-7", "26.2-R0.1-SNAPSHOT")):
            source = gradle(base, pin)
            for prefix in ("", "v", "v."):
                for suffix in ("", "-beta.1", "-rc.1"):
                    with self.subTest(base=base, prefix=prefix, suffix=suffix):
                        self.assertEqual((base + suffix, base, bool(suffix)),
                                         validate_release(prefix + base + suffix, bool(suffix), source))

    def test_two_component_current_beta_cannot_publish_stable(self):
        with self.assertRaisesRegex(ValueError, "Stable publication"):
            validate_release("26.4-1.2.1", False, gradle("26.4-1.2.1", "26.4.build.71-alpha"))

    def test_malformed_tags(self):
        for tag in ("", "26-1.2.1", "26.4.1.2-1.2.1", "26.4.1-1.2", "26.4.1-1.2.1-",
                    "26.4.1-1.2.1-beta..1", "26.4.1-1.2.1-beta.1\n", "--bad", "26.4.1-1.2.1 beta.1"):
            with self.subTest(tag=tag), self.assertRaises(ValueError):
                parse_tag(tag)

    def test_mismatches_are_rejected(self):
        with self.assertRaisesRegex(ValueError, "release type"):
            validate_release("26.4.1-1.2.1-beta.1", False, gradle())
        with self.assertRaisesRegex(ValueError, "release type"):
            validate_release("26.4.1-1.2.1", True, gradle())
        with self.assertRaisesRegex(ValueError, "Gradle project version"):
            validate_release("26.4.1-1.2.2-beta.1", True, gradle())

    def test_apply_preserves_pins_and_changes_only_the_project_version(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "build.gradle.kts"
            original = gradle()
            path.write_text(original, encoding="utf-8")
            apply_version(path, "26.4.1-1.2.1-beta.1")
            actual = path.read_text(encoding="utf-8")
            self.assertEqual("26.4.1-1.2.1-beta.1", project_version(actual))
            self.assertEqual(original.replace('version = "26.4.1-1.2.1"',
                                              'version = "26.4.1-1.2.1-beta.1"'), actual)


class PackageTest(unittest.TestCase):
    def make_jar(self, root, file_version, embedded_version, api, config=True):
        libs = root / "build" / "libs"
        libs.mkdir(parents=True, exist_ok=True)
        jar = libs / f"FragStealers-{file_version}.jar"
        with zipfile.ZipFile(jar, "w") as archive:
            archive.writestr("plugin.yml", f"version: '{embedded_version}'\napi-version: '{api}'\n")
            if config:
                archive.writestr("config.yml", "example: true\n")
        return jar

    def test_exact_beta_filename_metadata_and_checksum(self):
        version = "26.4.1-1.2.1-beta.1"
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            source = self.make_jar(root, version, version, "26.4.1")
            jar, checksum = stage_package(version, root)
            self.assertEqual(source.read_bytes(), jar.read_bytes())
            self.assertEqual(f"FragStealers-{version}.jar", jar.name)
            self.assertEqual(f"{jar.name}.sha256", checksum.name)
            self.assertEqual(f"{hashlib.sha256(jar.read_bytes()).hexdigest()}  {jar.name}\n",
                             checksum.read_text(encoding="utf-8"))

    def test_invalid_metadata_or_missing_resources_fail_before_staging(self):
        version = "26.4.1-1.2.1-beta.1"
        for embedded, api, config in (("26.4.1-1.2.1", "26.4.1", True),
                                      (version, "26.4", True), (version, "26.4.1", False)):
            with self.subTest(embedded=embedded, api=api, config=config):
                with tempfile.TemporaryDirectory() as tmp:
                    root = Path(tmp)
                    self.make_jar(root, version, embedded, api, config)
                    with self.assertRaises(ValueError):
                        stage_package(version, root)
                    self.assertFalse((root / "build" / "release").exists())

    def test_legacy_package_does_not_gain_a_new_api_metadata_requirement(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            version = "26.2-7-rc.1"
            self.make_jar(root, version, version, "26.2")
            jar, checksum = stage_package(version, root)
            self.assertTrue(jar.exists())
            self.assertTrue(checksum.exists())


if __name__ == "__main__":
    unittest.main()

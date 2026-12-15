"""Tests for scripts/i18n/crowdin_postprocess.py. Run: python3 -m unittest discover scripts/i18n/tests"""
import contextlib
import importlib.util
import io
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "crowdin_postprocess.py"
spec = importlib.util.spec_from_file_location("crowdin_postprocess", SCRIPT)
post = importlib.util.module_from_spec(spec)
spec.loader.exec_module(post)

COMPOSE = "composeApp/src/commonMain/composeResources"
ANDROID = "composeApp/src/androidMain/res"
WEAR = "wearApp/src/main/res"


def resources(*lines):
    return '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + "".join(
        f"    {line}\n" for line in lines) + "</resources>\n"


MASTER = resources('<string name="logo">Agency logo</string>',
                   '<string name="search">No events found for "%1$s"</string>')
FR_ESCAPED = resources("<string name=\"logo\">Logo de l\\'agence</string>",
                       '<string name="search">Aucun pour \\"%1$s\\"</string>')
FR_PLAIN = resources("<string name=\"logo\">Logo de l'agence</string>",
                     '<string name="search">Aucun pour "%1$s"</string>')
ONLY_COMMENTS = resources("<!-- Content description of the agency logo. -->")


class UnescapeTest(unittest.TestCase):
    def test_removes_escape_before_apostrophe_and_quote(self):
        self.assertEqual(post.unescape_quotes("l\\'agence \\\"x\\\""), "l'agence \"x\"")

    def test_keeps_escaped_backslash_and_other_escapes(self):
        self.assertEqual(post.unescape_quotes("a\\\\'b \\n \\u00e9"), "a\\\\'b \\n \\u00e9")

    def test_count_entries(self):
        self.assertEqual(post.count_entries(MASTER), 2)
        self.assertEqual(post.count_entries(ONLY_COMMENTS), 0)
        self.assertEqual(post.count_entries(resources('<plurals name="p"><item quantity="other">x</item></plurals>')), 1)


class RunTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.write(f"{COMPOSE}/values/strings.xml", MASTER)
        self.write(f"{ANDROID}/values/strings.xml", MASTER)
        self.write(f"{WEAR}/values/strings.xml", MASTER)

    def write(self, rel, text, newline="\n"):
        path = self.root / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text.replace("\n", newline), encoding="utf-8", newline="")
        return path

    def run_quiet(self, check):
        out = io.StringIO()
        with contextlib.redirect_stdout(out):
            code = post.run(self.root, check)
        return code, out.getvalue()

    def test_fix_mode_unescapes_compose_translations_only(self):
        compose = self.write(f"{COMPOSE}/values-fr/strings.xml", FR_ESCAPED)
        android = self.write(f"{ANDROID}/values-fr/strings.xml", FR_ESCAPED)
        code, _ = self.run_quiet(check=False)
        self.assertEqual(code, 0)
        self.assertEqual(compose.read_text(encoding="utf-8"), FR_PLAIN)
        # Android resources need the escapes: left as they are.
        self.assertEqual(android.read_text(encoding="utf-8"), FR_ESCAPED)

    def test_fix_mode_keeps_crlf_line_endings(self):
        compose = self.write(f"{COMPOSE}/values-fr/strings.xml", FR_ESCAPED, newline="\r\n")
        self.run_quiet(check=False)
        self.assertEqual(compose.read_bytes().decode("utf-8"), FR_PLAIN.replace("\n", "\r\n"))

    def test_fix_mode_fails_on_empty_translation_in_any_source_set(self):
        for base in (COMPOSE, ANDROID, WEAR):
            with self.subTest(base=base):
                empty = self.write(f"{base}/values-pt-rBR/strings.xml", ONLY_COMMENTS)
                code, out = self.run_quiet(check=False)
                self.assertEqual(code, 1)
                self.assertIn("EMPTY", out)
                empty.unlink()

    def test_check_mode_fails_on_escape_in_master_and_writes_nothing(self):
        master = self.write(f"{COMPOSE}/values/strings.xml", FR_ESCAPED)
        code, out = self.run_quiet(check=True)
        self.assertEqual(code, 1)
        self.assertIn("ESCAPED QUOTE", out)
        self.assertEqual(master.read_text(encoding="utf-8"), FR_ESCAPED)

    def test_check_mode_passes_on_clean_files(self):
        self.write(f"{COMPOSE}/values-fr/strings.xml", FR_PLAIN)
        self.write(f"{ANDROID}/values-fr/strings.xml", FR_ESCAPED)
        code, _ = self.run_quiet(check=True)
        self.assertEqual(code, 0)


if __name__ == "__main__":
    unittest.main()

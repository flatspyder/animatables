#!/usr/bin/env python3
"""Regression checks for discoverable, reachable demos in both viewers."""
import importlib.util
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("gallery", Path(__file__).with_name("generate-gallery.py"))
gallery = importlib.util.module_from_spec(spec)
spec.loader.exec_module(gallery)


class ApiIndexTest(unittest.TestCase):
    def test_preserves_overloads_helpers_and_modifier_receivers(self):
        entries = gallery.api_index({"TaskTimeline"})["declarations"]
        tasks = [e for e in entries if e["name"] == "TaskTimeline"]
        self.assertEqual(len(tasks), 2)
        self.assertEqual(sum(e["name"] == "AnimatedSparkline" for e in entries), 1)
        self.assertTrue(all(e["gallery"] == "#TaskTimeline" for e in tasks))
        self.assertIn("taskKey: (TimelineTask) -> Any", tasks[1]["signature"])
        by_name = {e["name"]: e for e in entries}
        self.assertTrue(by_name["Modifier.pressScale"]["signature"].endswith(": Modifier"))
        self.assertTrue(by_name["animateMetricAsState"]["signature"].endswith(": State<Float>"))
        self.assertEqual(by_name["CheckStatus"]["kind"], "enum class")
        self.assertNotIn("SparklineMorph", by_name)
        self.assertNotIn("VoiceAssistant", by_name)

    def test_gallery_exposes_keyed_overload_but_skips_hidden_bridge(self):
        generated = gallery.generate()[gallery.OUTPUT / "components-data.js"]
        self.assertIn("taskKey: (TimelineTask)", generated)
        self.assertEqual(generated.count("fun AnimatedSparkline("), 1)

    def test_changing_preview_frame_invalidates_both_theme_urls(self):
        sources = gallery.preview_source()
        frame = gallery.preview_hash(sources, {"previewStep": 3})
        self.assertNotEqual(frame, gallery.preview_hash(sources, {}))
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory)
            (output / "previews").mkdir()
            for suffix in ("", "-dark"):
                (output / f"previews/VoiceAssistant{suffix}.jpg").touch()
            html = gallery.generate(output)[output / "index.html"]
            self.assertIn(f"VoiceAssistant.jpg?v={frame[:12]}", html)
            self.assertIn(f"VoiceAssistant-dark.jpg?v={frame[:12]}", html)

    def test_source_only_gallery_keeps_summary_and_named_controls(self):
        with tempfile.TemporaryDirectory() as directory:
            output = Path(directory)
            page = gallery.generate(output)[output / "index.html"]
            self.assertIn('class="preview-placeholder">Follow a question', page)
            self.assertIn('aria-label="Play AI Conversation animation"', page)
            self.assertIn('aria-label="API and usage for AI Conversation"', page)

    def test_balances_nested_defaults_and_quoted_parentheses(self):
        signature = 'fun Example(text: String = ")", size: Int = f(1))'
        self.assertEqual(gallery.parameter_end(signature + " {}", 11), len(signature))


class CoverageTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        root = Path(self.directory.name)
        source, catalog, web = root / "library", root / "catalog", root / "web"
        for directory in (source, catalog, web / "src/wasmJsMain/kotlin"):
            directory.mkdir(parents=True)
        for name, value in (("SOURCE", source), ("CATALOG", catalog), ("GALLERY", web)):
            mocked = patch.object(gallery, name, value)
            mocked.start()
            self.addCleanup(mocked.stop)
        (source / "Widget.kt").write_text("@Composable\npublic fun Widget() {}")
        self.screen = catalog / "CatalogScreen.kt"
        self.screen.write_text('''
val demos = listOf(Demo("widget", "Widget", "Useful", Collection.Layout, "Widget"))
fun DemoContent(id: String) {
    when (id) { "widget" -> Widget() }
}
fun apiExample(id: String) = when (id) { "widget" -> "Widget()" }
fun App() { AnimatablesMotion() {} }
''')
        self.web = web / "src/wasmJsMain/kotlin/Gallery.kt"
        self.web.write_text('fun App() { AnimatablesMotion() { when (component) { "Widget" -> Widget() } } }')
        self.samples = [{"id": "Widget"}]

    def test_complete_viewers_pass(self):
        gallery.check_coverage(self.samples)

    def test_new_component_requires_both_demos(self):
        (gallery.SOURCE / "New.kt").write_text("@Composable\npublic fun New() {}")
        with self.assertRaisesRegex(ValueError, "missing=.*New"):
            gallery.check_coverage(self.samples)

    def test_orphaned_android_demo_fails_even_with_api_example(self):
        self.screen.write_text(self.screen.read_text().replace('when (id) { "widget" -> Widget() }', 'when (id) {}'))
        with self.assertRaisesRegex(ValueError, "registered, reachable"):
            gallery.check_coverage(self.samples)

    def test_unregistered_android_demo_fails(self):
        self.screen.write_text(self.screen.read_text().replace('Collection.Layout, "Widget"', 'Collection.Layout, "Other"'))
        with self.assertRaisesRegex(ValueError, "registered, reachable"):
            gallery.check_coverage(self.samples)

    def test_web_call_without_dispatch_fails(self):
        self.web.write_text('fun App() { AnimatablesMotion() { Widget() } }')
        with self.assertRaisesRegex(ValueError, "dispatch case"):
            gallery.check_coverage(self.samples)

    def test_duplicate_metadata_fails(self):
        with self.assertRaisesRegex(ValueError, "Duplicate"):
            gallery.check_coverage(self.samples * 2)


if __name__ == "__main__":
    unittest.main()

#!/usr/bin/env python3
"""Generate the HTML collection and browser data from public Kotlin declarations.

Demo configuration and short card summaries belong in gallery-samples.json. KDoc and signatures come
from commonMain. This intentionally small extractor fails on missing declarations;
it is not a general-purpose Kotlin parser or a replacement for Dokka.
"""
import argparse
import html
import hashlib
import json
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
GALLERY = ROOT / "web-gallery"
RESOURCES = GALLERY / "src/wasmJsMain/resources"
OUTPUT = GALLERY / "build/generated/gallery"
SOURCE = ROOT / "animatables/src/commonMain/kotlin/com/singleoriginapps/animatables"
CATALOG = ROOT / "catalog/src/main/kotlin/com/singleoriginapps/animatables/catalog"
SHARED = ROOT / "catalog/src/shared/kotlin/com/singleoriginapps/animatables/samples"


def check_coverage(samples):
    """Keep both viewers exhaustive as the public component surface grows.

    AnimatablesMotion is a scope, exercised by each viewer's global motion control,
    and animateMetricAsState drives the number and upload demos. Each visual composable needs a
    registered sample and reachable dispatch in both viewers.
    """
    public = set()
    for source in SOURCE.glob("*.kt"):
        public.update(re.findall(r"@Composable\s+public fun\s+(?:<[^>]+>\s*)?(\w+)\(", source.read_text()))
    recipes = {s["id"] for s in samples if s.get("group") == "Recipes"}
    if recipes & public:
        raise ValueError("Library components cannot be registered as recipes")
    expected = (public - {"AnimatablesMotion", "animateMetricAsState"}) | recipes
    registered = {sample['id'] for sample in samples}
    if len(registered) != len(samples):
        raise ValueError("Duplicate gallery component")
    if expected != registered:
        raise ValueError(f"Gallery coverage: missing={sorted(expected - registered)}, unknown={sorted(registered - expected)}")

    registry_file = CATALOG / "model/DemoRegistry.kt"
    screen = registry_file.read_text() if registry_file.exists() else (CATALOG / "CatalogScreen.kt").read_text()
    android = "\n".join(path.read_text() for path in CATALOG.rglob("*.kt"))
    shared = "\n".join(path.read_text() for path in SHARED.glob("*.kt"))
    web = (GALLERY / "src/wasmJsMain/kotlin/Gallery.kt").read_text()
    dispatch = []
    for match in re.finditer(r'\bfun\s+(?:DemoContent|MotionEffectDemo)\((?:[^()]|\([^()]*\))*\)\s*\{', android):
        depth, end = 1, match.end()
        while depth and end < len(android):
            depth += (android[end] == '{') - (android[end] == '}')
            end += 1
        dispatch.append(android[match.end():end - 1])
    android_dispatch = "\n".join(dispatch)
    # The registry's API field makes an Android card discoverable; a dispatch case
    # makes its body reachable. Checking calls alone would miss orphaned demos.
    entries = re.findall(r'Demo\(\s*"([^"]+)"\s*,\s*"[^"]*"\s*,\s*"[^"]*"\s*,\s*Collection\.\w+\s*,\s*"([^"]+)"\s*\)', screen)
    for name in sorted(expected):
        ids = [demo_id for demo_id, api in entries if api == name]
        if not ids or not any(re.search(r'"' + re.escape(demo_id) + r'"\s*->', android_dispatch) for demo_id in ids):
            raise ValueError(f"Android catalog needs a registered, reachable demo for {name}")
        if not re.search(r'\b' + re.escape(name) + r'\(', android + shared):
            raise ValueError(f"Android catalog does not call {name}")
        if not re.search(r'"' + re.escape(name) + r'"\s*->', web) or not re.search(r'\b' + re.escape(name) + r'\(', web + shared):
            raise ValueError(f"Web viewer needs a dispatch case calling {name}")
    for viewer, source in (("Android", android), ("Web", web)):
        if not re.search(r'\bAnimatablesMotion\(', source):
            raise ValueError(f"{viewer} viewer must exercise the motion preference scope")


def preview_source():
    # Include shared drawing helpers and modifiers, even when a card has its own Kotlin file.
    files = [*sorted(SOURCE.glob("*.kt")), GALLERY / "src/wasmJsMain/kotlin/Gallery.kt",
             RESOURCES / "playground.html", *sorted(SHARED.glob("*.kt"))]
    return hashlib.sha256(b''.join(file.read_bytes() for file in files))


def preview_hash(source, sample):
    digest = source.copy()
    digest.update(f"{sample.get('previewStep', 0)}:{sample.get('height', 300)}".encode())
    return digest.hexdigest()


def parameter_end(text, start):
    """Index just after the closing parenthesis of a Kotlin parameter list."""
    depth, quote, escaped = 0, None, False
    for index in range(start, len(text)):
        char = text[index]
        if quote:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == quote:
                quote = None
        elif char in "\"'":
            quote = char
        elif char == "(":
            depth += 1
        elif char == ")":
            depth -= 1
            if depth == 0:
                return index + 1
    raise ValueError(f"Unbalanced declaration at {text[start:start+40]}")


def api_index(components):
    """Index top-level common declarations, preserving overloads in source order."""
    entries = []
    header = re.compile(
        r"^public (fun|(?:data |enum )?class|object) (?:<[^>]+> )?((?:Modifier\.)?\w+)", re.M
    )
    for file in sorted(SOURCE.glob("*.kt")):
        text = file.read_text()
        for match in re.finditer(r"^public ", text, re.M):
            if re.search(r"@Deprecated\([^\n]*DeprecationLevel\.HIDDEN\)\s*(?:@Composable\s*)?$", text[:match.start()]):
                continue
            declaration = header.match(text, match.start())
            if not declaration:
                raise ValueError(f"Unsupported public declaration in {file.name} at {match.start()}")
            kind, name = declaration.groups()
            end = declaration.end()
            if text[end] == "(":
                end = parameter_end(text, end)
                result = re.match(r": [^={\n]+", text[end:])
                if result:
                    end += result.end()
            entry = dict(name=name, kind=kind, source=str(file.relative_to(ROOT)),
                         signature=text[match.end():end].rstrip())
            if name in components:
                entry["gallery"] = "#" + name
            entries.append(entry)
    return dict(schemaVersion=1, package="com.singleoriginapps.animatables",
                declarations=sorted(entries, key=lambda entry: entry["name"]))


def component_docs(text, name):
    match = re.search(r"/\*\*((?:(?!/\*\*).)*?)\*/\s*(?:@OptIn\([^)]*\)\s*)?@Composable\s+public fun\s+(?:<[^>]+>\s*)?" + re.escape(name) + r"\(", text, re.S)
    if not match:
        raise ValueError(f"No documented public composable: {name}")
    doc = "\n".join(re.sub(r"^\s*\* ?", "", line) for line in match.group(1).splitlines()).strip()
    paragraphs = [re.sub(r"\s+", " ", p).strip() for p in doc.split("\n\n")]
    # Display KDoc references as readable plain text. The complete original stays in source.
    paragraphs = [re.sub(r"\[([^\]]+)\]", r"\1", p).replace("`", "") for p in paragraphs]
    return paragraphs


def recipe_example(sample):
    """Extract the same compilable, state-hoisted function and optional fixture for both hosts."""
    name = sample["id"]
    def extract(file, function):
        text = (SHARED / file).read_text()
        match = re.search(r"@Composable\ninternal fun " + function + r"\(.*?\n\}", text, re.S)
        if not match:
            raise ValueError(f"Missing recipe {function}")
        return match.group().replace("internal fun ", "fun ", 1), re.findall(r"^import .*$", text, re.M)
    code, imports = extract("Recipes.kt", name)
    scenario, more = extract("RecipeScenarios.kt", name + "Sample")
    # Both panels can be copied together. Keep imports used by either function,
    # omitting explicit names already covered by a wildcard in the shared file.
    candidates = set(imports + more)
    names = set(re.findall(r"\w+", code + "\n" + scenario))
    required = []
    for statement in sorted(candidates):
        package, symbol = statement.rsplit(".", 1)
        if symbol == "*" or (symbol in names and package + ".*" not in candidates):
            required.append(statement)
    return dict(code=code, simulation=scenario, imports="\n".join(required))


def android_examples(output):
    samples = json.loads((GALLERY / "gallery-samples.json").read_text())
    recipes = {s["id"]: dict(**recipe_example(s), steps=s["steps"]) for s in samples if s["group"] == "Recipes"}
    lines = ["package com.singleoriginapps.animatables.catalog.model", ""]
    for field in ("code", "simulation", "imports", "steps"):
        lines.append(f"internal val recipe{field.title()} = mapOf(")
        for name, example in recipes.items():
            value = json.dumps(example[field], ensure_ascii=False).replace("$", "\\$")
            if field == "steps":
                value = "listOf(" + value[1:-1] + ")"
            lines.append(f'    "{name}" to {value},')
        lines.extend([")", ""])
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text("\n".join(lines))


def generate(output_dir=OUTPUT):
    samples = json.loads((GALLERY / "gallery-samples.json").read_text())
    check_coverage(samples)
    components, cards = [], []
    component_names = {s["id"] for s in samples if s["group"] != "Recipes"}
    index = api_index(component_names)
    signatures = {}
    for declaration in index["declarations"]:
        signatures.setdefault(declaration["name"], []).append(declaration["signature"])
    source_hash = preview_source()
    for i, sample in enumerate(samples):
        name = sample['id']
        source = SOURCE / f"{name}.kt"
        if sample['group'] == 'Recipes':
            source = SHARED / "Recipes.kt"
            sample.update(recipe_example(sample))
            signature = sample["code"].split(" {", 1)[0].removeprefix("@Composable\n")
            docs = [sample["summary"], "Use your own state and callbacks. The separate simulation drives this example with sample data."]
        else:
            signature = "\n\n".join(signatures[name])
            docs = component_docs(source.read_text(), name)
            if name == "TaskTimeline":
                docs.append("Use taskKey for reordering. Choose a unique ID that stays stable across status changes. Fixed sequences can use the default row index.")
            if name == "StreamingText":
                docs.append("Pass an AnnotatedString to preserve inline styling. See Stream Summary for an example.")
        title = sample.get("title") or re.sub(r"(?<=[a-z])(?=[A-Z])", " ", name)
        item = dict(sample, title=title, description=sample.get("summary", docs[0]),
                    guidance=docs if sample.get("summary", docs[0]) != docs[0] else docs[1:], signature=signature,
                    source=str(source.relative_to(ROOT)))
        components.append(item)
        esc = html.escape
        height = sample.get("height", 300)
        # Name the actual entry point used by the recipe.
        api = name
        if sample["group"] == "Recipes":
            calls = re.findall(r"\b(\w+)\(", sample["code"])
            api = next(call for call in calls if call in component_names)
        if all((output_dir / f"previews/{name}{suffix}.jpg").exists() for suffix in ("", "-dark")):
            version = preview_hash(source_hash, sample)[:12]
            preview = f'<img src="previews/{esc(name)}.jpg?v={version}" alt="{esc(title)} resting-state preview" loading="{"eager" if i < 3 else "lazy"}" width="864" height="{height * 2}">'
            preview = f'<picture><source media="(prefers-color-scheme: dark)" srcset="previews/{esc(name)}-dark.jpg?v={version}">{preview}</picture>'
        else:
            preview = f'<span class="preview-placeholder">{esc(title)} preview</span>'
        cards.append(f'''<article class="component" data-component="{esc(name)}">
  <div class="card-visual" style="aspect-ratio:432/{height}">{preview}</div>
  <div class="card-info"><span class="card-meta"><span>{esc(sample['group'])}</span><span class="live-label">Live</span></span><h3>{esc(title)}</h3><p class="component-description">{esc(item["description"])}</p><span class="component-api">{esc(api)}()</span><div class="card-actions"><button class="card-play" aria-controls="inline-renderer" data-play="{esc(name)}" aria-label="Play {esc(title)} animation"><svg aria-hidden="true" viewBox="0 0 24 24"><path fill="currentColor" stroke="none" d="M6 3L21 12 6 21Z"/></svg>Play</button><button class="card-details" data-details="{esc(name)}" aria-haspopup="dialog" aria-label="API and usage for {esc(title)}">API &amp; usage</button></div></div>
</article>''')
    template = (GALLERY / "index.template.html").read_text()
    output = template.replace("<!-- COMPONENT_CARDS -->", "\n".join(cards)).replace("{{COMPONENT_COUNT}}", str(len(components)))
    output = output.replace("{{LIBRARY_COUNT}}", str(sum(c["group"] != "Recipes" for c in components)))
    for group in {c['group'] for c in components}:
        output = output.replace("{{COUNT_" + group + "}}", str(sum(c['group'] == group for c in components)))
    # Escape HTML-significant characters even though this JSON is an external script.
    payload = json.dumps(components, ensure_ascii=False, indent=2).replace("<", "\\u003c").replace(">", "\\u003e")
    return {output_dir / "index.html": output,
            output_dir / "api-index.json": json.dumps(index, ensure_ascii=False, indent=2) + '\n',
            output_dir / "preview-sources.json": json.dumps({c['id']: preview_hash(source_hash, c) for c in components}, indent=2) + '\n',
            output_dir / "components-data.js": "// Generated by scripts/generate-gallery.py; edit Kotlin KDoc or gallery-samples.json.\nwindow.galleryComponents = " + payload + ";\n"}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="fail when generated resources have drifted")
    parser.add_argument("--check-previews", action="store_true", help="also check the source provenance of captured previews")
    parser.add_argument("--check-coverage", action="store_true", help="check Android/web component coverage without generating files")
    parser.add_argument("--output-dir", type=Path, default=OUTPUT, help="generated resource directory (default: build/generated/gallery)")
    parser.add_argument("--android-examples", type=Path, help="write the Android recipe source strings")
    args = parser.parse_args()
    if args.android_examples:
        android_examples(args.android_examples)
        raise SystemExit(0)
    if args.check_coverage:
        check_coverage(json.loads((GALLERY / "gallery-samples.json").read_text()))
        print("All public components are covered by Android and web viewers.")
        raise SystemExit(0)
    for path, content in generate(args.output_dir).items():
        if args.check:
            if not path.exists() or path.read_text() != content:
                raise SystemExit(f"Stale gallery resource: {path.relative_to(ROOT)}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content)
    if args.check_previews:
        source_hash = preview_source()
        manifest = json.loads((args.output_dir / "previews/manifest.json").read_text())
        for sample in json.loads((GALLERY / "gallery-samples.json").read_text()):
            name = sample['id']
            if manifest['components'].get(name) != preview_hash(source_hash, sample) or not all(
                (args.output_dir / f"previews/{name}{suffix}.jpg").exists() for suffix in ("", "-dark")
            ):
                raise SystemExit(f"Stale or missing component preview: {name}")
    print("Gallery content is current." if args.check else "Generated gallery from Kotlin KDoc and signatures.")

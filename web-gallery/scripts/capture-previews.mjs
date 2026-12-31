// Optional build-time snapshots. Requires Playwright in web-gallery/node_modules.
// The gallery itself has no npm runtime dependency on Playwright.
import { createHash } from 'node:crypto';
import { mkdir, readFile, readdir, writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const gallery = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const samples = JSON.parse(await readFile(path.join(gallery, 'gallery-samples.json'), 'utf8'));
const resources = path.join(gallery, 'src/wasmJsMain/resources');
const root = path.dirname(gallery);
const base = new URL(process.argv[2] || 'http://127.0.0.1:8080/');
if (!['http:', 'https:'].includes(base.protocol)) throw new Error('Serve the built gallery over HTTP.');
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE || undefined });
const output = path.join(gallery, 'build/generated/gallery/previews');
const manifest = { viewport: { width: 432, height: 300 }, motion: false, components: {} };
try {
  const provenance = await fetch(new URL('preview-sources.json', base));
  if (!provenance.ok) throw new Error('Build and serve the current gallery before capturing previews.');
  const builtSources = await provenance.json();
  await mkdir(output, { recursive: true });
  const page = await browser.newPage({ viewport: manifest.viewport, deviceScaleFactor: 2,
    colorScheme: 'light', reducedMotion: 'reduce' });
  let request = 0;
  await page.goto(new URL("playground.html", base).href);
  await page.waitForSelector("html[data-rendered-component]", {state:"attached",timeout:45000});
  for (const { id, group, tone, height = 300 } of samples) {
    const hash = createHash('sha256');
    for (const file of [
      ...(group === "Recipes" ? [] : [path.join(root, `animatables/src/commonMain/kotlin/com/singleoriginapps/animatables/${id}.kt`)]),
      path.join(gallery, 'src/wasmJsMain/kotlin/Gallery.kt'),
      path.join(resources, 'playground.html'),
      ...(await readdir(path.join(root, 'catalog/src/shared/kotlin/com/singleoriginapps/animatables/samples')))
        .filter(file => file.endsWith('.kt')).sort()
        .map(file => path.join(root, 'catalog/src/shared/kotlin/com/singleoriginapps/animatables/samples', file)),
    ]) hash.update(await readFile(file));
    hash.update(tone + ":" + height);
    const digest = hash.digest('hex');
    if (builtSources[id] !== digest) throw new Error(`Built source differs for ${id}. Rebuild before capturing.`);
    await page.setViewportSize({width:432, height});
    for (const dark of [false, true]) {
      const config = {type:"animatables-config", component:id, dark, tone, motion:false, step:0,
        replay:0, request:++request};
      await page.evaluate(data => window.postMessage(data, location.origin), config);
      await page.locator(`html[data-rendered-request="${request}"]`).waitFor({state:"attached"});
      await page.screenshot({path:path.join(output, `${id}${dark ? "-dark" : ""}.jpg`), type:"jpeg", quality:94});
    }
    manifest.components[id] = digest;
    console.log(`Captured ${id}`);
  }
  await writeFile(path.join(output, 'manifest.json'), JSON.stringify(manifest, null, 2) + '\n');
} finally {
  await browser.close();
}

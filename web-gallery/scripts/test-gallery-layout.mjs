// Run against a served gallery with the same Chromium setup as capture-previews.mjs.
import assert from 'node:assert/strict';
const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({ executablePath: process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE || undefined });
try {
  const page = await browser.newPage({ viewport: { width: 1440, height: 960 }, reducedMotion: 'reduce' });
  await page.goto(process.argv[2] || 'http://127.0.0.1:8080/');
  await page.evaluate(() => document.fonts.ready);
  const visible = page.locator('article[data-component]:visible');
  const cards = () => visible.evaluateAll(nodes => nodes.map(node => {
    const { x, y, width, right } = node.getBoundingClientRect();
    return { id: node.dataset.component, x, y, width, right };
  }));
  const first = ['AiConversation', 'VoiceAssistant', 'LiveCaptionText', 'AnimatedSparkline', 'StatusCheck'];
  const all = await cards();
  assert.deepEqual(all.slice(0, 5).map(card => card.id), first);
  assert.deepEqual(all.map(card => card.id), await page.evaluate(() => window.galleryComponents.map(item => item.id)));
  for (const width of [1440, 1050, 1049, 821, 768, 681, 680, 390, 320]) {
    await page.setViewportSize({ width, height: 960 });
    const tiles = await cards();
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), width + 'px page overflow');
    const [ai, voice, caption, plot, status] = tiles;
    assert.equal(tiles.filter(tile => tile.y === ai.y).length, width > 680 ? 2 : 1);
    assert.equal(tiles.filter(tile => tile.y === caption.y).length, width >= 1050 ? 3 : width > 680 ? 2 : 1);
    if (width >= 1050) {
      assert.ok(ai.width > voice.width && plot.width > caption.width && status.width < caption.width);
      assert.ok(Math.abs(voice.right - status.right) < 1);
    }
    assert.ok(tiles.every(tile => tile.x >= 0 && tile.right <= width));
    const collisions = await visible.evaluateAll(nodes => nodes.filter(node => {
      const title = node.querySelector('h2').getBoundingClientRect();
      const actions = node.querySelector('.card-actions').getBoundingClientRect();
      return title.right > actions.left || actions.right > node.getBoundingClientRect().right;
    }).map(node => node.dataset.component));
    assert.deepEqual(collisions, [], width + 'px card actions');
  }
  // Opening the live sample replaces the triangle with a longer next-step label.
  await page.locator('[data-play="AiConversation"]').click();
  await page.locator('#inline-preview.live').waitFor({ timeout: 45000 });
  const card = visible.first();
  await card.locator('.card-play', { hasText: 'Append words' }).waitFor();
  const title = await card.locator('h2').boundingBox();
  assert.ok(title.height <= 42, 'Narrow live title should fit two lines');
  for (const width of [320, 1440]) {
    await page.setViewportSize({ width, height: 960 });
    await page.waitForFunction(() => {
      const a = document.querySelector('.playing .card-visual').getBoundingClientRect();
      const b = document.querySelector('#inline-preview').getBoundingClientRect();
      return ['x', 'y', 'width', 'height'].every(key => Math.abs(a[key] - b[key]) <= 1);
    });
  }
  await page.click('#theme');
  assert.ok(await page.locator('html.dark').count());
  if (await card.locator('img').count()) {
    await page.waitForFunction(() => document.querySelector('.component img').currentSrc.includes('-dark.jpg'));
  }
  await page.click('[data-filter="Recipes"]');
  assert.equal(await page.locator('#inline-preview.live').count(), 0);
  const tileWidth = (await cards())[0].width;
  assert.ok((await cards()).every(tile => Math.abs(tile.width - tileWidth) < 1));
  await page.keyboard.press('/');
  await page.keyboard.type('Voice Assistant');
  assert.deepEqual((await cards()).map(tile => tile.id), ['VoiceAssistant']);
  await page.fill('#search', 'Live Caption');
  assert.ok(await page.isVisible('#empty'));
  await page.click('#clear-search');
  assert.deepEqual(await cards(), all);
  console.log('PASS featured rows, compact playback, resizing, dark previews and filtered grids');
} finally {
  await browser.close();
}

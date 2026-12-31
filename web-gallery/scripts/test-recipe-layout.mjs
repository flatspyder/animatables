// Run against a served production gallery with the same Chromium setup as capture-previews.
import assert from 'node:assert/strict';

const { chromium } = await import(process.env.PLAYWRIGHT_MODULE || 'playwright');
const browser = await chromium.launch({executablePath:process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE || undefined});
try {
  const page = await browser.newPage({reducedMotion:'reduce'});
  const base = new URL(process.argv[2] || 'http://127.0.0.1:8080/');
  const frame = page.frameLocator('#playground');
  const text = label => frame.getByText(label, {exact:true});
  const advance = page.locator('#advance');
  const position = async node => {
    // A web semantics node follows the current Compose layout on the next draw.
    await node.waitFor();
    await page.evaluate(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done))));
    const {x, y} = await node.boundingBox();
    return {x, y};
  };
  for (const width of [320, 390, 660, 768, 860, 861, 1024, 1440]) {
    await page.setViewportSize({width, height:960});
    await page.goto(new URL('?width=' + width + '#RefreshInbox?largeText=1', base).href, {waitUntil:'domcontentloaded'});
    await page.locator('#runtime.ready').waitFor({timeout:45000});
    const title = await position(text('Inbox'));
    const action = await position(advance);
    for (const label of ['Refreshing', 'Couldn’t sync inbox', 'Refreshing', 'Updated just now']) {
      await advance.click();
      const notice = await position(text(label));
      const heading = await position(text('Inbox'));
      assert.ok(Math.abs(heading.x - title.x) <= 1 && Math.abs(heading.y - title.y) <= 1,
        width + 'px moved the inbox during ' + label);
      assert.ok(Math.abs(notice.x - title.x) <= 1, width + 'px misaligned ' + label);
      assert.ok(Math.abs((await position(advance)).y - action.y) <= 1, width + 'px moved the action');
    }
    assert.ok(await page.locator('dialog').evaluate(el => el.scrollWidth <= el.clientWidth + 1),
      width + 'px overflowed the dialog');
    for (const id of ['previous','next','close-dialog']) {
      const button = await page.locator('#' + id).boundingBox();
      assert.ok(button.width >= 44 && button.height >= 44, width + 'px shrank ' + id);
    }
    console.log('PASS enlarged inbox and dialog at ' + width + 'px');
    await page.locator('#close-dialog').click();
  }
} finally {
  await browser.close();
}

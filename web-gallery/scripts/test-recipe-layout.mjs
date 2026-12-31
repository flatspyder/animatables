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
  const bounds = async node => {
    // A web semantics node follows the current Compose layout on the next draw.
    await node.waitFor();
    await page.evaluate(() => new Promise(done => requestAnimationFrame(() => requestAnimationFrame(done))));
    const box = await node.boundingBox();
    return {...box, bottom: box.y + box.height, right: box.x + box.width};
  };
  for (const width of [320, 390, 660, 768, 860, 861, 1024, 1440]) {
    await page.setViewportSize({width, height:960});
    await page.goto(new URL('?width=' + width + '#RefreshInbox?largeText=1', base).href, {waitUntil:'domcontentloaded'});
    await page.locator('#runtime.ready').waitFor({timeout:45000});
    const title = await bounds(text('Inbox'));
    const initialSubtitle = await bounds(text('Showing saved messages'));
    const initialSubject = await bounds(text('Travel receipt · Lisbon'));
    assert.ok(initialSubtitle.y >= title.bottom - 1, width + 'px overlapped header subtitle');
    assert.ok(initialSubject.y > initialSubtitle.bottom, width + 'px did not place messages below header');
    for (const label of ['Refreshing', 'Couldn’t sync inbox', 'Refreshing', 'Updated just now']) {
      await advance.click();
      const notice = await bounds(text(label));
      const heading = await bounds(text('Inbox'));
      const subject = await bounds(text('Travel receipt · Lisbon'));
      assert.ok(Math.abs(heading.x - title.x) <= 1, width + 'px shifted inbox heading horizontally during ' + label);
      assert.ok(Math.abs(subject.x - initialSubject.x) <= 1, width + 'px shifted messages horizontally during ' + label);
      assert.ok(notice.y >= heading.bottom - 1, width + 'px placed ' + label + ' above header');
      assert.ok(notice.bottom <= subject.y + 1, width + 'px did not keep ' + label + ' above messages');
      assert.ok(notice.x >= heading.x - 1, width + 'px overflowed ' + label + ' before header reading edge');
      if (label === 'Couldn’t sync inbox') {
        const retry = await bounds(text('Retry'));
        assert.ok(retry.y >= heading.bottom - 1 && retry.bottom <= subject.y + 1,
          width + 'px placed Retry outside inline recovery notice');
      }
      if (label === 'Updated just now') {
        assert.ok(Math.abs(notice.x - title.x) <= 1, width + 'px misaligned synced subtitle');
        await bounds(text('3 unread'));
        const arrived = await bounds(text('Boarding pass · Gate B12'));
        assert.ok(arrived.y >= notice.bottom - 1 && arrived.bottom <= subject.y + 1,
          width + 'px did not place new synced message above existing messages');
      }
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

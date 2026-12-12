const { chromium } = require('playwright');
const fs = require('fs'), path = require('path');
const [src, out, size] = [process.argv[2], process.argv[3], +process.argv[4] || 384];
(async () => {
  const b = await chromium.launch(); const p = await b.newPage({ viewport: { width: size, height: size }, deviceScaleFactor: 1 });
  for (const f of fs.readdirSync(src).filter(f => f.endsWith('.svg'))) {
    const data = fs.readFileSync(path.join(src, f)).toString('base64');
    await p.setContent(`<html><body style="margin:0;background:transparent"><img src="data:image/svg+xml;base64,${data}" style="width:${size}px;height:${size}px;display:block"></body></html>`);
    await p.screenshot({ path: path.join(out, f.replace('.svg', '.png')), omitBackground: true });
  }
  await b.close();
})();

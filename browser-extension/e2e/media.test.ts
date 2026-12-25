/**
 * The media-query bar, page side, in a real browser: the built inspector lists the stylesheets of the
 * responsive fixture, and at the widths the bar sets the matching rule visibly applies.
 */
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, before, test } from "node:test";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright-core";
import type { Browser, Page } from "playwright-core";
// @ts-expect-error plain .mjs build script without types
import { buildInspector } from "../scripts/build-inspector.mjs";

const fixture = fileURLToPath(new URL("../../test-fixtures/responsive-site/", import.meta.url));
let browser: Browser;
let page: Page;

before(async () => {
  const executablePath = process.env.CHROME_PATH;
  browser = executablePath
    ? await chromium.launch({ executablePath })
    : await chromium.launch({ channel: "chrome" }).catch(() => chromium.launch());
  page = await browser.newPage();
  await page.route("http://site.test/**", (route) => {
    const path = new URL(route.request().url()).pathname.slice(1);
    route.fulfill({
      body: readFileSync(fixture + path), contentType: path.endsWith(".css") ? "text/css" : "text/html",
    });
  });
  await page.goto("http://site.test/index.html");
  await page.addScriptTag({ content: buildInspector() as string });
});

after(() => browser?.close());

test("the built inspector reports every stylesheet of the page", async () => {
  const report = await page.evaluate(() => (window as any).startInspector.mediaSheets());
  assert.deepEqual(report, {
    sheets: [
      {
        href: "/css/site.css",
        queries: ["(max-width: 900px)", "screen and (max-width: 480px)", "(min-width: 1100px)"],
      },
      { href: "/css/print.css", queries: ["print"] },
    ],
  });
});

test("script-added styles are reported by their queries, a closed foreign sheet by its name", async () => {
  const other = await browser.newPage();
  await other.route("http://**.test/**", (route) => route.request().url().endsWith(".css")
    ? route.fulfill({ body: "@media (max-width: 500px) { p { color: red } }", contentType: "text/css" })
    : route.fulfill({ body: '<link rel="stylesheet" href="http://cdn.test/kit.css">', contentType: "text/html" }));
  await other.goto("http://site.test/");
  await other.addStyleTag({ content: "@media (max-width: 640px) { p { margin: 0 } }" });
  await other.addScriptTag({ content: buildInspector() as string });
  const report = await other.evaluate(() => (window as any).startInspector.mediaSheets());
  assert.deepEqual(report, { sheets: [{ unread: "cdn.test/kit.css" }, { queries: ["(max-width: 640px)"] }] });
  await other.close();
});

test("at 390 px the phone rule visibly applies, at 768 px the tablet rule", async () => {
  const look = async (width: number) => {
    await page.setViewportSize({ width, height: 700 });
    return page.evaluate(() => ({
      note: getComputedStyle(document.querySelector(".layout-note")!, "::after").content,
      columns: getComputedStyle(document.querySelector(".cards")!).gridTemplateColumns.split(" ").length,
      inner: innerWidth,
    }));
  };
  assert.deepEqual(await look(390), { note: '"Phone layout: one column"', columns: 1, inner: 390 });
  assert.deepEqual(await look(768), { note: '"Tablet layout: two columns"', columns: 2, inner: 768 });
  assert.deepEqual(await look(1280), { note: '"Desktop layout: three columns"', columns: 3, inner: 1280 });
});

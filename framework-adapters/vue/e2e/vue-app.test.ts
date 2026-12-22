/**
 * The built inspector against a real Vue app: real Vite dev server, real Vue dev build, real Chrome and
 * real (trusted) mouse clicks. Needs Google Chrome, or CHROME_PATH pointing to a Chromium browser.
 * The expected messages are shared with the Kotlin test that opens them in the IDE fixture.
 */
import assert from "node:assert/strict";
import { readFileSync, realpathSync } from "node:fs";
import { after, before, test } from "node:test";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright-core";
import type { Browser, Page } from "playwright-core";
import { createServer } from "vite";
import type { ViteDevServer } from "vite";
// @ts-expect-error plain .mjs build script without types
import { buildInspector } from "../../../browser-extension/scripts/build-inspector.mjs";

const fixture = realpathSync(fileURLToPath(new URL("../../../test-fixtures/vue-site", import.meta.url)));
const golden = JSON.parse(
  readFileSync(new URL("../../../test-fixtures/protocol/vue-messages.json", import.meta.url), "utf8"),
) as Record<string, string>;

let server: ViteDevServer;
let browser: Browser;
let page: Page;

before(async () => {
  server = await createServer({ root: fixture, configFile: `${fixture}/vite.config.js`, logLevel: "error", server: { port: 0 } });
  await server.listen();
  const executablePath = process.env.CHROME_PATH;
  browser = executablePath
    ? await chromium.launch({ executablePath })
    : await chromium.launch({ channel: "chrome" }).catch(() => chromium.launch()); // else Playwright's own Chromium
  page = await browser.newPage();
  // Test-only: open the overlay's shadow root so the highlight boxes can be counted.
  await page.addInitScript(() => {
    const attach = Element.prototype.attachShadow;
    Element.prototype.attachShadow = function (init) {
      return attach.call(this, { ...init, mode: "open" });
    };
  });
  await page.goto(server.resolvedUrls!.local[0]!);
  await page.waitForSelector("li.item");
  await start();
});

/** Injects the built inspector into the loaded page, as the plugin does. */
async function start(): Promise<void> {
  await page.addScriptTag({ content: buildInspector() as string });
  await page.evaluate((root) => {
    const w = window as any;
    w.sent = [];
    w.inspector = w.startInspector(
      { send: (m: string) => w.sent.push(m), subscribe: (r: (m: string) => void) => ((w.receive = r), () => {}) },
      [root],
    );
    w.inspector.setInspectMode(true);
  }, fixture);
}

after(async () => {
  await browser?.close();
  await server?.close();
});

async function clicked(selector: string): Promise<string> {
  await page.evaluate(() => void ((window as any).sent.length = 0));
  await page.click(selector);
  return page.evaluate(() => (window as any).sent[0] as string);
}
const boxes = (selector = ".box.hl") => page.evaluate((wanted) => {
  for (const el of document.documentElement.children) {
    if (el.shadowRoot) return el.shadowRoot.querySelectorAll(wanted).length;
  }
  return -1;
}, selector);

test("a click reports the component file, its name and which instance was clicked", async () => {
  assert.equal(await clicked("li.item:nth-child(2) .label"), golden.todoItemLabel);
  assert.equal(await clicked("h1.panel-title"), golden.panelTitle);
});

test("slot content belongs to the component that wrote it", async () => {
  assert.equal(await clicked("p.intro"), golden.slotContent);
});

test("markup from v-html is unmappable and offers the component around it", async () => {
  const message = JSON.parse(await clicked("em.raw")) as { type: string; ancestor: { path: string } };
  assert.equal(message.type, "unmappable");
  assert.equal(message.ancestor.path, "src/App.vue");
});

test("the page reports the component files it shows", async () => {
  const paths = await page.evaluate(() => (window as any).inspector.paths() as string[]);
  assert.deepEqual([...paths].sort(), ["src/App.vue", "src/components/Panel.vue", "src/components/TodoItem.vue"]);
});

test("highlight from the editor frames every instance of the component", async () => {
  await page.evaluate(() => (window as any).receive('{"v":1,"type":"highlight","path":"src/components/TodoItem.vue","offset":0}'));
  assert.equal(await boxes(), 3);
  await page.evaluate(() => (window as any).receive('{"v":1,"type":"clear"}'));
  assert.equal(await boxes(), 0);
});

test("hovering names the component", async () => {
  await page.hover("li.item:nth-child(1) .hint");
  await page.waitForFunction(() => {
    for (const el of document.documentElement.children) {
      const tip = el.shadowRoot?.querySelector(".tip")?.textContent;
      if (tip?.includes("<TodoItem>") && tip.includes("src/components/TodoItem.vue")) return true;
    }
    return false;
  }, null, { timeout: 5000 });
});

// Last, because it leaves the page of the tests above.
test("a component with several root elements is one instance", async () => {
  await page.goto(new URL("multi-root.html", server.resolvedUrls!.local[0]).href);
  await page.waitForSelector("dd");
  await start();
  const message = JSON.parse(await clicked("dd:nth-of-type(2)")) as { index: number; count: number };
  assert.deepEqual([message.index, message.count], [1, 2]);
  await page.evaluate(() =>
    (window as any).receive('{"v":1,"type":"highlight","path":"src/components/Term.vue","offset":0,"index":1}'));
  assert.equal(await boxes(), 4, "all roots of all instances are framed");
  assert.equal(await boxes(".box.em"), 2, "both roots of the chosen instance are emphasized");
});

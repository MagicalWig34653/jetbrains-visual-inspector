/**
 * The built inspector against real PHP pages: `php -S` with the prepend script, real Chrome and trusted mouse
 * events. Every expected location is written as "file:line" of the fixture source.
 * Needs `php` 8+ (skipped without it, except on CI) and Google Chrome, Playwright's Chromium or CHROME_PATH.
 * The `styles` messages are shared with the Kotlin test that opens them in the IDE fixture.
 */
import assert from "node:assert/strict";
import { spawn, spawnSync } from "node:child_process";
import type { ChildProcess } from "node:child_process";
import { readFileSync, realpathSync, writeFileSync } from "node:fs";
import { createServer } from "node:net";
import { after, before, test } from "node:test";
import { fileURLToPath } from "node:url";
import { chromium } from "playwright-core";
import type { Browser, Page } from "playwright-core";
// @ts-expect-error plain .mjs build script without types
import { buildInspector } from "../scripts/build-inspector.mjs";

const repo = realpathSync(fileURLToPath(new URL("../..", import.meta.url)));
const fixture = `${repo}/test-fixtures/php-site`;
const goldenFile = `${repo}/test-fixtures/protocol/styles-messages.json`;
const relatedGolden = `${repo}/test-fixtures/protocol/related-files.json`;
const hasPhp = spawnSync("php", ["-r", "exit(PHP_VERSION_ID >= 80000 ? 0 : 1);"]).status === 0;
const skip = !hasPhp && !process.env.CI ? "no php 8+ on PATH" : false;

let server: ChildProcess;
let browser: Browser;
let page: Page;
let origin: string;

const freePort = () => new Promise<number>((done) => {
  const probe = createServer().listen(0, "127.0.0.1", () => {
    const { port } = probe.address() as { port: number };
    probe.close(() => done(port));
  });
});

before(async () => {
  if (skip) return;
  const port = await freePort();
  origin = `http://127.0.0.1:${port}`;
  server = spawn(
    "php",
    ["-d", `auto_prepend_file=${repo}/php-support/visual-inspector-prepend.php`, "-S", `127.0.0.1:${port}`, "-t", fixture],
    { env: { ...process.env, VISUAL_INSPECTOR_DEV: "1", VISUAL_INSPECTOR_ROOT: repo }, stdio: "ignore" },
  );
  for (let i = 0; i < 50; i++) {
    if (await fetch(`${origin}/status.php`).then((r) => r.ok, () => false)) break;
    await new Promise((r) => setTimeout(r, 100));
  }
  const executablePath = process.env.CHROME_PATH;
  browser = executablePath
    ? await chromium.launch({ executablePath })
    : await chromium.launch({ channel: "chrome" }).catch(() => chromium.launch());
  page = await browser.newPage();
  await page.addInitScript(() => {
    const attach = Element.prototype.attachShadow;
    Element.prototype.attachShadow = function (init) {
      return attach.call(this, { ...init, mode: "open" });
    };
  });
  await start();
});

/** Loads the shop page and injects the built inspector, as the plugin does. */
async function start(): Promise<void> {
  await page.goto(`${origin}/shop.php`);
  await page.addScriptTag({ content: buildInspector() as string });
  await page.evaluate(() => {
    const w = window as any;
    w.sent = [];
    w.styles = [];
    w.inspector = w.startInspector({
      send: (m: string) => w.sent.push(m),
      styles: (m: string) => w.styles.push(m),
      highlighted: (n: number) => (w.highlighted = n),
      subscribe: (r: (m: string) => void) => ((w.receive = r), () => {}),
    });
    w.inspector.setInspectMode(true);
  });
}

after(async () => {
  await browser?.close();
  server?.kill();
});

/** "path:line" of a data-vi-src offset, from the fixture file. */
function at(path: string, offset: number): string {
  const text = readFileSync(`${repo}/${path}`, "utf8");
  return `${path.replace("test-fixtures/php-site/", "")}:${text.slice(0, offset).split("\n").length}`;
}

async function click(selector: string): Promise<{ message: any; styles: any }> {
  await page.evaluate(() => {
    const w = window as any;
    w.sent.length = 0;
    w.styles.length = 0;
  });
  await page.click(selector, { position: { x: selector === "nav.top" ? 600 : 2, y: 2 } });
  const [message, styles] = await page.evaluate(() => [(window as any).sent[0], (window as any).styles[0]]);
  return { message: JSON.parse(message as string), styles: styles ? JSON.parse(styles as string) : null };
}

const CLICKS: [string, string][] = [
  ["div.hero", "shop.php:19"],
  ["h1", "shop.php:20"],
  ["p.lead", "shop.php:21"],
  ["nav.top", "partials/menu.php:2"],
  ["nav.top a >> nth=1", "partials/menu.php:4"],
  ["ul.products li >> nth=0", "shop.php:25"],
  ["ul.products li >> nth=2", "shop.php:25"],
  ["span.name >> nth=1", "shop.php:25"],
  ["h2.sub", "shop.php:28"],
  ["p.many", "shop.php:30"],
  ["div.box", "shop.php:34"],
  ["input.qty", "shop.php:35"],
];

for (const [selector, expected] of CLICKS) {
  test(`click on ${selector} leads to ${expected}`, { skip }, async () => {
    const { message } = await click(selector);
    assert.equal(message.type, "navigate", JSON.stringify(message));
    assert.equal(at(message.path, message.offset), expected);
  });
}

test("the conditional attribute on the loop item survives the location attribute", { skip }, async () => {
  assert.equal(await page.locator("ul.products li.active").count(), 1);
});

test("HTML built in a PHP string is unmappable and offers the body around it", { skip }, async () => {
  const { message } = await click("em.echoed");
  assert.equal(message.type, "unmappable");
  assert.equal(at(message.ancestor.path, message.ancestor.offset), "shop.php:17");
});

test("hovering names the element and its file, without offsets", { skip }, async () => {
  await page.hover("p.lead");
  await page.waitForFunction(() => {
    for (const el of document.documentElement.children) {
      const tip = el.shadowRoot?.querySelector(".tip");
      if (tip) return tip.textContent === "p.lead  test-fixtures/php-site/shop.php";
    }
    return false;
  }, undefined, { timeout: 3000 });
});

const boxes = () => page.evaluate(() => {
  for (const el of document.documentElement.children) {
    if (el.shadowRoot) return el.shadowRoot.querySelectorAll(".box.hl").length;
  }
  return -1;
});

test("highlight from the editor frames every rendered instance", { skip }, async () => {
  const { message } = await click("span.name >> nth=0");
  await page.evaluate((m) => (window as any).receive(m),
    JSON.stringify({ v: 1, type: "highlight", path: message.path, offset: message.offset }));
  assert.equal(await boxes(), 3);
});

test("highlight from a CSS rule frames every element it applies to", { skip }, async () => {
  await page.evaluate(() => (window as any).inspector.highlightSelector(".products li"));
  assert.equal(await boxes(), 3);
});

test("the host learns how many places a highlight framed, and that nothing matched", { skip }, async () => {
  const framed = (selector: string) =>
    page.evaluate((s) => ((window as any).inspector.highlightSelector(s), (window as any).highlighted), selector);
  assert.equal(await framed(".products li"), 3);
  assert.equal(await framed(".not-on-this-page"), 0);
  assert.equal(await framed("title"), 0); // matched, but nothing to see
});

test("the report says which declarations another rule overrides, and the computed values", { skip }, async () => {
  await start();
  const { styles } = await click("span.name >> nth=0");
  const rule = (selector: string, media?: string) =>
    styles.rules.find((r: any) => r.selector.join() === selector && r.media === media);
  assert.deepEqual(rule(".name").lost, []);
  assert.deepEqual(rule("span").lost, ["font-weight"]);
  assert.equal(styles.computed["font-weight"], "600");
});

test("cascade layers, !important, the style attribute and pseudo elements decide what is overridden", { skip }, async () => {
  await start();
  await page.evaluate(() => {
    const style = document.createElement("style");
    style.setAttribute("data-vi-src", "x.html:0");
    style.textContent = [
      "@layer base, theme;",
      "@layer theme { p.probe { color: red; margin: 0; } }",
      "@layer base { #probe { color: blue; padding: 1px !important; } }",
      "p { color: green; margin-top: 3px; padding: 2px; top: 1px !important; }",
      "p.probe { top: 2px; left: 1px; }",
      "p::before { content: 'x'; color: black; }",
    ].join("\n");
    document.head.append(style);
    const p = document.createElement("p");
    p.id = "probe";
    p.className = "probe";
    p.style.left = "5px";
    document.body.append(p);
    (window as any).styles.length = 0;
  });
  await page.click("#probe"); // the inspector only listens to real clicks
  const rules = JSON.parse(await page.evaluate(() => (window as any).styles.at(-1)));
  const of = (selector: string) => rules.rules.find((r: any) => r.selector.join() === selector);
  const lost = (selector: string) => [...of(selector).lost].sort();
  // Unlayered beats layered, the later layer beats the earlier one, !important reverses both.
  assert.deepEqual(lost("p"), ["padding-bottom", "padding-left", "padding-right", "padding-top"]);
  assert.deepEqual(lost("p.probe"), ["left"].concat(["top"]).sort());
  assert.ok(lost("#probe").includes("color"));
  assert.ok(!lost("#probe").includes("padding-top"));
  assert.ok(lost("p.probe") && of("p::before").inactive);
  assert.deepEqual(rules.inlineState.lost, []);
  assert.deepEqual(rules.shorthands.margin, ["margin-top", "margin-right", "margin-bottom", "margin-left"]);
});

test("a click reports the CSS rules of the element", { skip }, async () => {
  await start();
  const seen: Record<string, unknown> = {};
  for (const [name, selector] of [["lead", "p.lead"], ["name", "span.name >> nth=0"], ["item", "ul.products li >> nth=0"]]) {
    seen[name!] = (await click(selector!)).styles;
  }
  if (process.env.UPDATE_GOLDEN) writeFileSync(goldenFile, JSON.stringify(seen, null, 2) + "\n");
  assert.deepEqual(seen, JSON.parse(readFileSync(goldenFile, "utf8")));
});

test("the page reports its includes, stylesheets and scripts", { skip }, async () => {
  await start();
  const report = await page.evaluate(() => (window as any).inspector.related());
  if (process.env.UPDATE_GOLDEN) writeFileSync(relatedGolden, JSON.stringify(report, null, 2) + "\n");
  assert.deepEqual(report, JSON.parse(readFileSync(relatedGolden, "utf8")));
  assert.ok(report.includes.includes("test-fixtures/php-site/partials/menu.php"));
  assert.deepEqual(report.styles, ["/css/shop.css", "/css/base.css"]);
  assert.deepEqual(report.scripts, ["/js/shop.js"]);
});

const color = (selector: string) => page.locator(selector).first().evaluate((el) => getComputedStyle(el).color);

test("unsaved CSS typed in the editor shows in the page, and reloading restores the file", { skip }, async () => {
  const css = readFileSync(`${fixture}/css/shop.css`, "utf8") + "\n.name { color: rgb(1, 2, 3); }\n";
  await page.evaluate((text) => (window as any).inspector.applyCss("test-fixtures/php-site/css/shop.css", text), css);
  assert.equal(await color("span.name"), "rgb(1, 2, 3)");
  // The @import inside the live copy still resolves against the stylesheet's own address.
  await page.waitForFunction(() => getComputedStyle(document.body).marginTop === "16px");
  await page.evaluate(() => (window as any).inspector.reloadStyles());
  await page.waitForFunction(() => getComputedStyle(document.querySelector("span.name")!).color !== "rgb(1, 2, 3)");
});

test("typing CSS never shows the page without the styles its stylesheet imports", { skip }, async () => {
  await start();
  const css = readFileSync(`${fixture}/css/shop.css`, "utf8");
  for (const colour of ["rgb(1, 2, 3)", "rgb(4, 5, 6)"]) {
    // Read in the same task as the edit: what a frame painted right now would show.
    const margin = await page.evaluate((text) => {
      (window as any).inspector.applyCss("test-fixtures/php-site/css/shop.css", text);
      return getComputedStyle(document.body).marginTop;
    }, `${css}\n.name { color: ${colour}; }\n`);
    assert.equal(margin, "16px");
    await page.waitForFunction((wanted) => getComputedStyle(document.querySelector("span.name")!).color === wanted, colour);
    assert.equal(await page.evaluate(() => getComputedStyle(document.body).marginTop), "16px");
    await page.waitForFunction(() => document.querySelectorAll("style[data-vi-live]").length === 1);
  }
  await page.evaluate(() => (window as any).inspector.reloadStyles());
  await page.waitForFunction(() => !document.querySelector("style[data-vi-live]"));
});

test("after live CSS moves the layout, frames follow their elements and the hover frame goes", { skip }, async () => {
  await start();
  await page.hover("span.name >> nth=1");
  await page.evaluate(() => (window as any).inspector.highlightSelector("span.name"));
  const css = readFileSync(`${fixture}/css/shop.css`, "utf8") + "\n.name { display: block; margin-top: 60px; }\n";
  await page.evaluate((text) => (window as any).inspector.applyCss("test-fixtures/php-site/css/shop.css", text), css);
  // The @import of the live copy arrives a moment later and moves everything once more.
  await page.waitForFunction(() => getComputedStyle(document.body).marginTop === "16px");
  await page.waitForTimeout(100);
  const found = await page.evaluate(() => {
    const host = [...document.documentElement.children].find((el) => el.shadowRoot)!;
    const top = (el: Element) => Math.round(el.getBoundingClientRect().top);
    return {
      elements: [...document.querySelectorAll("span.name")].map(top),
      frames: [...host.shadowRoot!.querySelectorAll(".box.hl")].map(top),
      hover: getComputedStyle(host.shadowRoot!.querySelector(".box:not(.hl)")!).display,
    };
  });
  assert.deepEqual(found.frames, found.elements);
  assert.equal(found.hover, "none");
  // Deleting the rule again moves everything back once the older copy is gone.
  await page.evaluate((text) => (window as any).inspector.applyCss("test-fixtures/php-site/css/shop.css", text),
    readFileSync(`${fixture}/css/shop.css`, "utf8"));
  await page.waitForFunction(() => document.querySelectorAll("style[data-vi-live]").length === 1);
  const back = await page.evaluate(() => {
    const host = [...document.documentElement.children].find((el) => el.shadowRoot)!;
    const top = (el: Element) => Math.round(el.getBoundingClientRect().top);
    return {
      elements: [...document.querySelectorAll("span.name")].map(top),
      frames: [...host.shadowRoot!.querySelectorAll(".box.hl")].map(top),
    };
  });
  assert.deepEqual(back.frames, back.elements);
});

const hoverTip = () => page.evaluate(() => {
  const host = [...document.documentElement.children].find((el) => el.shadowRoot)!;
  const tip = host.shadowRoot!.querySelector<HTMLElement>(".tip")!;
  return tip.style.display === "none" ? "" : tip.textContent!;
});

test("a highlight below the visible part scrolls the page to it", { skip }, async () => {
  await page.setViewportSize({ width: 800, height: 120 });
  await start();
  await page.evaluate(() => (window as any).inspector.highlightSelector("input.qty"));
  const seen = await page.locator("input.qty").evaluate((el) => {
    const r = el.getBoundingClientRect();
    return r.top >= 0 && r.bottom <= window.innerHeight;
  });
  assert.equal(seen, true);
  await page.setViewportSize({ width: 1280, height: 720 });
});

test("frames stay on their elements when the preview gets narrower", { skip }, async () => {
  await start();
  await page.evaluate(() => (window as any).inspector.highlightSelector("p.lead"));
  await page.setViewportSize({ width: 320, height: 720 });
  await page.evaluate(() => new Promise((done) => requestAnimationFrame(() => requestAnimationFrame(done))));
  const widths = await page.evaluate(() => {
    const host = [...document.documentElement.children].find((el) => el.shadowRoot)!;
    const width = (el: Element) => Math.round(el.getBoundingClientRect().width);
    return [width(host.shadowRoot!.querySelector(".box.hl")!), width(document.querySelector("p.lead")!)];
  });
  assert.equal(widths[0], widths[1]);
  await page.setViewportSize({ width: 1280, height: 720 });
});

test("Escape in the preview removes the highlight", { skip }, async () => {
  await start();
  await page.evaluate(() => (window as any).inspector.highlightSelector(".products li"));
  await page.keyboard.press("Escape");
  assert.equal(await boxes(), 0);
});

test("an element can be chosen and opened with the keyboard alone", { skip }, async () => {
  await start();
  for (let i = 0; i < 20 && !(await hoverTip()).startsWith("div.hero"); i++) {
    await page.keyboard.press(i === 0 ? "Alt+ArrowDown" : "Alt+ArrowRight");
  }
  await page.keyboard.press("Alt+ArrowDown");
  assert.match(await hoverTip(), /^h1 /);
  await page.keyboard.press("Enter");
  const message = JSON.parse(await page.evaluate(() => (window as any).sent.at(-1) as string));
  assert.equal(at(message.path, message.offset), "shop.php:20");
});

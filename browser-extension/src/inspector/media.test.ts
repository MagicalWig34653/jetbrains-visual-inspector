import assert from "node:assert/strict";
import { test } from "node:test";
import { mediaReport } from "./media.ts";

const ORIGIN = "http://localhost:8000";
const sheet = (href: string | null, rules: unknown[] = [], owner: unknown = null) => ({ href, ownerNode: owner, cssRules: rules });
const doc = (styleSheets: unknown[], cookie = "") => ({
  location: { href: `${ORIGIN}/index.php`, origin: ORIGIN }, cookie, styleSheets,
}) as unknown as Document;

test("lists linked, imported and <style> sheets of this origin, each once", () => {
  const style = { getAttribute: (name: string) => (name === "data-vi-src" ? "index.php:40" : null) };
  const imported = sheet(`${ORIGIN}/css/base.css`);
  const report = mediaReport(doc([
    sheet(`${ORIGIN}/css/site.css`, [{ styleSheet: imported }]),
    sheet(`${ORIGIN}/css/base.css`),
    sheet(null, [], style),
  ], "a=1; vi_docroot=public"));
  assert.deepEqual(report, {
    docroot: "public",
    sheets: [{ href: "/css/site.css" }, { href: "/css/base.css" }, { src: "index.php:40" }],
  });
});

test("a sheet whose rules cannot be read is still listed", () => {
  const broken = { href: `${ORIGIN}/a.css`, ownerNode: null, get cssRules(): never { throw new Error("cors"); } };
  assert.deepEqual(mediaReport(doc([broken])), { sheets: [{ href: "/a.css" }] });
});

const mediaRule = (mediaText: string, cssRules: unknown[] = []) => ({ media: { mediaText }, cssRules });
const hidden = (href: string) => ({ href, ownerNode: null, get cssRules(): never { throw new Error("cors"); } });

test("sends the media queries of a sheet, nested ones included", () => {
  const nested = { cssRules: [mediaRule("(max-width: 500px)", [mediaRule("print")])] };
  const imported = { media: { mediaText: "screen" }, styleSheet: sheet(`${ORIGIN}/b.css`) };
  assert.deepEqual(mediaReport(doc([sheet(`${ORIGIN}/a.css`, [imported, nested])])).sheets, [
    { href: "/a.css", queries: ["(max-width: 500px)", "print"] },
    { href: "/b.css" },
  ]);
});

test("styles a script added are reported by their queries", () => {
  assert.deepEqual(mediaReport(doc([sheet(null, [mediaRule("(max-width: 500px)")]), sheet(null)])).sheets, [
    { queries: ["(max-width: 500px)"] },
  ]);
});

test("a stylesheet of another address is read if it allows that, and named if not", () => {
  const open = sheet("https://fonts.example.com/open.css", [mediaRule("(min-width: 700px)")]);
  assert.deepEqual(mediaReport(doc([open, hidden("https://cdn.example.com/x.css?v=1")])).sheets, [
    { queries: ["(min-width: 700px)"] },
    { unread: "cdn.example.com/x.css" },
  ]);
});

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
    sheet("https://cdn.example.com/x.css"),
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

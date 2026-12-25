import assert from "node:assert/strict";
import { test } from "node:test";
import { relatedFiles } from "./related.ts";

const origin = "http://localhost:8000";

function sheet(href: string | null, imports: unknown[] = [], live?: string) {
  return {
    href: href && new URL(href, origin).href,
    ownerNode: live ? { getAttribute: () => live } : null,
    cssRules: imports.map((styleSheet) => ({ styleSheet })),
  };
}

function page(parts: { sheets?: unknown[]; scripts?: string[]; comments?: string[]; cookie?: string }) {
  const comments = [...(parts.comments ?? [])];
  return {
    location: new URL("/shop.php?x=1", origin),
    cookie: parts.cookie ?? "",
    styleSheets: parts.sheets ?? [],
    scripts: (parts.scripts ?? []).map((src) => ({ src: src && new URL(src, origin).href })),
    createTreeWalker: () => ({ nextNode: () => (comments.length ? { data: comments.shift() } : null) }),
  } as unknown as Document & { location: URL };
}

test("lists linked and imported stylesheets and own scripts by their address path", () => {
  const report = relatedFiles(page({
    sheets: [sheet("/css/shop.css", [sheet("/css/base.css")]), sheet(null)],
    scripts: ["/js/shop.js", "", "https://cdn.example.com/lib.js", "/js/shop.js?v=2"],
  }));
  assert.equal(report.page, "/shop.php");
  assert.deepEqual(report.styles, ["/css/shop.css", "/css/base.css"]);
  assert.deepEqual(report.scripts, ["/js/shop.js"]);
  assert.deepEqual(report.includes, []);
});

test("keeps the stylesheet a live copy stands in for, and skips other origins", () => {
  const report = relatedFiles(page({
    sheets: [sheet(null, [], "/css/shop.css"), sheet("https://fonts.example.com/a.css")],
  }));
  assert.deepEqual(report.styles, ["/css/shop.css"]);
});

test("reads the files PHP reports at the end of the page and the web root cookie", () => {
  const report = relatedFiles(page({
    comments: [" unrelated ", 'vi-includes ["shop.php","lib/settings.php",7]'],
    cookie: "a=1; vi_docroot=web%2Fpublic",
  }));
  assert.deepEqual(report.includes, ["shop.php", "lib/settings.php"]);
  assert.equal(report.docroot, "web/public");
});

test("ignores a broken include comment", () => {
  assert.deepEqual(relatedFiles(page({ comments: ["vi-includes [", "vi-includes {}"] })).includes, []);
});

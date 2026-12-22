import assert from "node:assert/strict";
import { test } from "node:test";
import { matchable, rebase, specificity, splitList } from "./styles.ts";

test("selector lists split at top-level commas only", () => {
  assert.deepEqual(splitList(".a, :is(.b, .c) d, [x=\"1,2\"]"), [".a", ":is(.b, .c) d", "[x=\"1,2\"]"]);
});

test("ids weigh more than classes, classes more than element names", () => {
  assert.ok(specificity("#a") > specificity(".a.b.c.d"));
  assert.ok(specificity(".a") > specificity("html body ul li a"));
  assert.ok(specificity(".products li.active") > specificity(".products li"));
  assert.equal(specificity(":where(#a) p"), specificity("p"));
});

test("states and pseudo elements do not hide a rule from its element", () => {
  assert.equal(matchable("a:hover::after"), "a:not(#vi-none):not(#vi-none)");
  assert.equal(matchable("li:first-child"), "li:first-child");
});

test("relative addresses in a copied stylesheet stay relative to the file", () => {
  const css = '@import "base.css"; .a { background: url(../img/a.png) } .b { background: url("data:image/png;base64,AA") }';
  assert.equal(
    rebase(css, "http://localhost:8000/css/site.css"),
    '@import "http://localhost:8000/css/base.css"; .a { background: url("http://localhost:8000/img/a.png") } .b { background: url("data:image/png;base64,AA") }',
  );
});

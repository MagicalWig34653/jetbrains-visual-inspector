import assert from "node:assert/strict";
import { test } from "node:test";
import { inheritedStyles, matchable, rebase,specificity, splitList } from "./styles.ts";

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

/** The few members of an element, a style and a stylesheet that the cascade reads. */
function style(declarations: Record<string, string>): any {
  return Object.assign(Object.keys(declarations), {
    getPropertyPriority: () => "",
    getPropertyValue: (name: string) => declarations[name] ?? "",
  });
}
function element(name: string, parent: any = null, inline?: Record<string, string>): any {
  return {
    tagName: name.toUpperCase(),
    parentElement: parent,
    style: style(inline ?? {}),
    matches: (selector: string) => selector === name,
    hasAttribute: (attribute: string) => attribute === "style" && inline !== undefined,
    getAttribute: () => null,
  };
}
function sheet(...rules: [string, Record<string, string>][]): any {
  return {
    disabled: false,
    ownerNode: { getAttribute: () => "site.css" },
    cssRules: rules.map(([selectorText, declarations]) => ({ selectorText, style: style(declarations) })),
  };
}

test("inherited declarations name their ancestor, nearest first, and are lost to nearer ones", () => {
  const body = element("body");
  const list = element("ul", body, { "letter-spacing": "1px", margin: "0" });
  const item = element("li", list);
  const found = inheritedStyles(item, [sheet(
    ["body", { color: "black", "font-size": "14px", margin: "0", "letter-spacing": "2px" }],
    ["ul", { color: "blue", "--accent": "red" }],
    ["li", { "font-size": "12px" }],
  )]);
  assert.deepEqual(found, [
    {
      tag: "ul",
      label: "ul",
      rules: [{ selector: ["ul"], nth: 0, href: "site.css", set: ["color", "--accent"], lost: [] }],
      inlineState: { set: ["letter-spacing"], lost: [] },
    },
    {
      tag: "body",
      label: "body",
      rules: [{
        selector: ["body"], nth: 0, href: "site.css",
        set: ["color", "font-size", "letter-spacing"], lost: ["color", "font-size", "letter-spacing"],
      }],
    },
  ]);
});

test("inherit, unset and revert hand the ancestor's declaration through instead of overriding it", () => {
  const body = element("body");
  const list = element("ul", body, { "font-size": "inherit" });
  const link = element("a", list);
  const found = inheritedStyles(link, [sheet(
    ["body", { color: "black", "font-size": "14px", cursor: "help", "font-weight": "700" }],
    ["a", { color: "inherit", cursor: "unset", "font-weight": "revert" }],
  )]);
  assert.deepEqual(found.map((from) => from.rules.map((rule) => rule.lost)), [[], [[]]]);
  assert.deepEqual(found[0]!.inlineState, { set: ["font-size"], lost: [] });
});

test("an ancestor that passes nothing on is left out", () => {
  const item = element("li", element("ul", element("body")));
  assert.deepEqual(inheritedStyles(item, [sheet(["ul", { margin: "0", padding: "0" }], ["body::before", { color: "red" }])]), []);
});

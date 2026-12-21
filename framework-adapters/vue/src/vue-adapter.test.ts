import assert from "node:assert/strict";
import { test } from "node:test";
import { createVueAdapter } from "./vue-adapter.ts";

const root = "/home/dev/shop";
const adapter = createVueAdapter([root]);

const component = (file: string | undefined, extra: object = {}) => ({
  type: { ...(file === undefined ? {} : { __file: file }), ...extra },
});
const element = (props: object) => ({ tagName: "DIV", parentElement: null, getAttribute: () => null, ...props });

test("maps an element to the component whose template wrote it, not the one that received it as slot content", () => {
  const author = component(`${root}/src/App.vue`, { __name: "App" });
  const receiver = component(`${root}/src/Panel.vue`, { __name: "Panel" });
  const match = adapter.locate(element({ __vnode: { ctx: author }, __vueParentComponent: receiver }));
  assert.deepEqual(match?.location, { path: "src/App.vue", offset: 0 });
  assert.equal(match?.component, "App");
  assert.equal(match?.instance, author);
});

test("falls back to the parent component for hoisted nodes without an author", () => {
  const owner = component(`${root}/src/Panel.vue`);
  const match = adapter.locate(element({ __vnode: { ctx: null }, __vueParentComponent: owner }));
  assert.equal(match?.location.path, "src/Panel.vue");
  assert.equal(match?.component, "Panel", "name from the file when the component declares none");
});

test("elements Vue did not render are not mapped", () => {
  assert.equal(adapter.locate(element({})), null);
});

test("components outside the project, in node_modules or without a .vue file are not mapped", () => {
  for (const file of [undefined, "/elsewhere/src/A.vue", "/home/dev/shop-two/A.vue", `${root}/node_modules/lib/B.vue`,
    `${root}/src/C.tsx`, `${root}/../secret.vue`, "Panel.vue"]) {
    const owner = component(file);
    assert.equal(adapter.locate(element({ __vnode: { ctx: owner } })), null, String(file));
  }
});

test("accepts any of the given roots, Windows separators and a trailing slash", () => {
  const two = createVueAdapter(["/link/shop/", "C:\\work\\shop"]);
  for (const file of ["/link/shop/src/A.vue", "C:/work/shop/src/A.vue"]) {
    assert.equal(two.locate(element({ __vnode: { ctx: component(file) } }))?.location.path, "src/A.vue");
  }
});

test("hostile page values never throw", () => {
  const throwing = element({});
  Object.defineProperty(throwing, "__vnode", { get() { throw new Error("no"); } });
  assert.equal(adapter.locate(throwing), null);
  assert.equal(adapter.locate(element({ __vnode: { ctx: { type: { __file: 42 } } } })), null);
  const longName = component(`${root}/A.vue`, { __name: "x".repeat(500) });
  assert.equal(adapter.locate(element({ __vnode: { ctx: longName } }))?.component, "A");
});

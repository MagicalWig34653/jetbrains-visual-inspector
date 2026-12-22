# vue-site

A small Vue 3 app for the Vue adapter: component roots, repeated instances, slot content, `v-html` and
static markup. Run `npx vite` here (dependencies come from the repository root `npm ci`), then open
`http://localhost:5173/` in the Visual Inspector preview. The E2E test in `framework-adapters/vue/e2e/`
drives the same app in a real browser.

`multi-root.html` shows a component with two root elements (`Term.vue`), which counts as one instance.

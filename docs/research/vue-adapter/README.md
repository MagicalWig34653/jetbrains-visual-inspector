# Vue adapter: run in the local test IDE (2026-12-22)

WebStorm 2026.2.3 (`runIde`), a separate Vue 3 + Vite project (copy of `test-fixtures/vue-site`), real clicks in
the preview. A temporary, uncommitted driver typed the address, trusted the origin and saved the window
images, because screen capture was not available. Each step in the light and the dark theme:

| File | Check here |
| --- | --- |
| `1-hover-*.png` | The label over the pointer names the component `<TodoItem>` and its file |
| `2-click-*.png` | The click opened `TodoItem.vue`; the status line below the preview says so |
| `3-highlight-*.png` | "Highlight" from `TodoItem.vue` frames all three instances |

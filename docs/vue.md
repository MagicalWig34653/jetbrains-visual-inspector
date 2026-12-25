# Vue components in the Visual Inspector preview

Works with Vue 3 on the Vite development server. Nothing has to be installed in or changed in your project.

1. Start your dev server yourself (`npm run dev`). The plugin never starts servers.
2. In the IDE run Tools > "Open Local Server Page in Visual Inspector" and enter the address, e.g.
   `http://localhost:5173/`.
3. Click "Trust localhost:…" above the page and confirm once.
4. Hover an element to see its component; click to open the component's `.vue` file.
5. With the caret in a `.vue` file, "Highlight in Visual Inspector Preview" frames every instance of that
   component; "Next Instance" steps through them. A component with several root elements (also a
   teleported one) is one instance: all its parts are framed and emphasized together.

## Limits (ADR 0012)

- The component file opens at its start, not at the template line.
- Markup from `v-html` or other scripts has no component of its own; the inspector offers the one around it.
- Elements inside third-party components are offered the surrounding component of your project.
- Not mapped: production builds, Vue 2, a dev server in a container or VM with other file paths.

A small demo app is in `test-fixtures/vue-site/`.

/**
 * Vue 3 adapter. A Vue development build keeps on each rendered element the vnode (`__vnode`, whose
 * `ctx` is the instance whose template wrote it) and the parent instance (`__vueParentComponent`);
 * the Vite plugin records the single-file component as `type.__file`. That is enough to name the
 * component file, not the line in its template, so the offset is always 0. Production builds keep none
 * of this and stay unmapped. Nothing has to be added to the user's project.
 */
import type { FrameworkAdapter, SourceMatch } from "../../../browser-extension/src/inspector/adapter.ts";

interface Instance {
  type?: { __file?: unknown; __name?: unknown; name?: unknown };
}

const slashes = (path: string) => path.split("\\").join("/");
const withoutTrailingSlash = (path: string) => (path.endsWith("/") ? path.slice(0, -1) : path);

/** `file` relative to the first root containing it, if it is a `.vue` file of the project itself. */
function projectPath(file: unknown, roots: readonly string[]): string | null {
  if (typeof file !== "string") return null;
  const full = slashes(file);
  for (const root of roots) {
    if (!full.startsWith(root + "/")) continue;
    const relative = full.slice(root.length + 1);
    const segments = relative.split("/");
    if (!relative.endsWith(".vue") || segments.includes("..") || segments.includes("node_modules")) return null;
    return relative;
  }
  return null;
}

function componentName(type: Instance["type"], path: string): string {
  const declared = type?.__name ?? type?.name;
  if (typeof declared === "string" && /^[A-Za-z][A-Za-z0-9_-]{0,63}$/.test(declared)) return declared;
  return path.slice(path.lastIndexOf("/") + 1, -".vue".length).slice(0, 64);
}

export function createVueAdapter(projectRoots: readonly string[]): FrameworkAdapter {
  const roots = projectRoots.map((root) => withoutTrailingSlash(slashes(root))).filter(Boolean);
  return {
    locate(element): SourceMatch | null {
      try {
        const node = element as { __vnode?: { ctx?: Instance | null }; __vueParentComponent?: Instance | null };
        const instance = node.__vnode?.ctx ?? node.__vueParentComponent;
        if (!instance) return null;
        const path = projectPath(instance.type?.__file, roots);
        if (path === null) return null;
        return { location: { path, offset: 0 }, component: componentName(instance.type, path), instance };
      } catch {
        return null; // page objects may throw
      }
    },
  };
}

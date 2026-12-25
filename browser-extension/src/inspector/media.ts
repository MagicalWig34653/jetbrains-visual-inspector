/**
 * Media-query bar, page side: which stylesheets the page uses. The IDE reads the `@media` rules from the
 * project files itself, so the bar follows unsaved edits and every rule has a line to open.
 */
import { locationOf } from "./core.ts";

export interface MediaSheets {
  /** Web root inside the project, as the PHP script reports it. */
  docroot?: string;
  /** Address path of a stylesheet file, or `src`: "path:offset" of the `<style>` tag. */
  sheets: ({ href: string } | { src: string })[];
}

const MAX_SHEETS = 40;

export function mediaReport(doc: Document): MediaSheets {
  const found = new Map<string, MediaSheets["sheets"][number]>();

  function walk(sheet: CSSStyleSheet, depth: number): void {
    if (found.size >= MAX_SHEETS || depth > 8) return;
    if (sheet.href) {
      const url = new URL(sheet.href, doc.location.href);
      if (url.origin === doc.location.origin) found.set(url.pathname, { href: url.pathname });
    } else {
      const at = sheet.ownerNode ? locationOf(sheet.ownerNode as Element) : null;
      if (at) found.set(`${at.path}:${at.offset}`, { src: `${at.path}:${at.offset}` });
    }
    try {
      for (const rule of sheet.cssRules as unknown as Iterable<{ styleSheet?: CSSStyleSheet }>) {
        if (rule.styleSheet) walk(rule.styleSheet, depth + 1);
      }
    } catch {
      // stylesheets of other origins hide their rules
    }
  }

  for (const sheet of doc.styleSheets) walk(sheet, 0);

  let docroot: string | undefined;
  try {
    const value = /(?:^|;\s*)vi_docroot=([^;]*)/.exec(doc.cookie)?.[1];
    docroot = value ? decodeURIComponent(value) : undefined;
  } catch {
    // a malformed cookie: the IDE searches the project instead
  }
  return { ...(docroot ? { docroot } : {}), sheets: [...found.values()] };
}

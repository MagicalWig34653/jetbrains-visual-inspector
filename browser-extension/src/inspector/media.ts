/**
 * Media-query bar, page side: which stylesheets the page uses. The IDE reads the `@media` rules from the
 * project files itself, so the bar follows unsaved edits and every rule has a line to open.
 */
import { locationOf } from "./core.ts";

export interface Sheet {
  /** Address path of a stylesheet file of this origin. */
  href?: string;
  /** "path:offset" of the `<style>` tag. */
  src?: string;
  /** Media queries of the sheet, for the case that the IDE finds no file for it. */
  queries?: string[];
  /** A stylesheet the browser does not let the page read. */
  unread?: string;
}

export interface MediaSheets {
  /** Web root inside the project, as the PHP script reports it. */
  docroot?: string;
  sheets: Sheet[];
}

// Bounds that keep the report within what the IDE accepts.
const MAX_SHEETS = 40;
const MAX_QUERIES = 150;
const MAX_QUERY_CHARS = 200;
const MAX_NAME_CHARS = 100;

interface Rule {
  media?: { mediaText: string };
  cssRules?: Iterable<Rule>;
  styleSheet?: CSSStyleSheet;
}

export function mediaReport(doc: Document): MediaSheets {
  const found = new Map<string, Sheet>();
  let queryCount = 0;

  function walk(sheet: CSSStyleSheet, depth: number): void {
    if (found.size >= MAX_SHEETS || depth > 8) return;
    const url = sheet.href ? new URL(sheet.href, doc.location.href) : null;
    const local = url?.origin === doc.location.origin;
    const entry: Sheet = {};
    if (url && local) entry.href = url.pathname;
    else if (!url) {
      const at = sheet.ownerNode ? locationOf(sheet.ownerNode as Element) : null;
      if (at) entry.src = `${at.path}:${at.offset}`;
    }

    const queries = new Set<string>();
    const imports: CSSStyleSheet[] = [];
    function collect(rules: Iterable<Rule>, nesting: number): void {
      for (const rule of rules) {
        if (rule.styleSheet) imports.push(rule.styleSheet);
        if (!rule.cssRules || nesting > 8) continue;
        const text = rule.media?.mediaText;
        if (text && queryCount + queries.size < MAX_QUERIES) queries.add(text.slice(0, MAX_QUERY_CHARS));
        collect(rule.cssRules, nesting + 1);
      }
    }
    try {
      collect(sheet.cssRules as unknown as Iterable<Rule>, 0);
    } catch {
      // other origins hide their rules; a local file is read by the IDE anyway
      if (url && !local) entry.unread = `${url.host}${url.pathname}`.slice(0, MAX_NAME_CHARS);
    }
    if (queries.size) entry.queries = [...queries];
    queryCount += queries.size;

    if (Object.keys(entry).length) {
      found.set(entry.href ?? entry.src ?? entry.unread ?? `#${found.size}`, entry);
    }
    for (const imported of imports) walk(imported, depth + 1);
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

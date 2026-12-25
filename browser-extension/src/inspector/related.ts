/**
 * The files behind the loaded page, for the related-files bar. Everything here is page data: the IDE
 * resolves each entry inside the project and lists only files that exist there.
 */

/** Linked stylesheet copies carry the address of the file they show (see `applyCss`). */
const LIVE_COPY = "data-vi-live";
/** The PHP support appends one comment with the files it included. */
const INCLUDES_PREFIX = "vi-includes ";
const MAX_FILES = 100;
const MAX_COMMENT = 32_000;
const SHOW_COMMENT = 128; // NodeFilter.SHOW_COMMENT

export interface RelatedReport {
  /** Address path of the page. */
  page: string;
  /** Project-relative web root, when the server says it. */
  docroot?: string;
  /** Project-relative paths of the files PHP included for this page. */
  includes: string[];
  /** Address paths of the stylesheets and scripts of this origin. */
  styles: string[];
  scripts: string[];
}

export function relatedFiles(doc: Document = document): RelatedReport {
  const here = new URL((doc.location as { href: string }).href);
  const own = (address: string | null | undefined): string | null => {
    if (!address) return null;
    const url = new URL(address, here);
    return url.origin === here.origin ? url.pathname : null;
  };

  const styles = new Set<string>();
  const walk = (sheet: CSSStyleSheet): void => {
    if (styles.size >= MAX_FILES) return;
    const owner = sheet.ownerNode as Element | null;
    const path = own(owner?.getAttribute?.(LIVE_COPY) ?? sheet.href);
    if (path) styles.add(path);
    let rules: CSSRuleList;
    try {
      rules = sheet.cssRules; // throws for stylesheets of other origins
    } catch {
      return;
    }
    for (const rule of Array.from(rules)) {
      const imported = (rule as CSSImportRule).styleSheet;
      if (imported) walk(imported);
    }
  };
  for (const sheet of Array.from(doc.styleSheets)) walk(sheet);

  const scripts = new Set<string>();
  for (const script of Array.from(doc.scripts)) {
    const path = own(script.src);
    if (path && scripts.size < MAX_FILES) scripts.add(path);
  }

  const root = docroot(doc.cookie);
  return {
    page: here.pathname,
    ...(root ? { docroot: root } : {}),
    includes: includes(doc),
    styles: [...styles],
    scripts: [...scripts],
  };
}

function includes(doc: Document): string[] {
  const walker = doc.createTreeWalker(doc, SHOW_COMMENT);
  let found: string | undefined;
  // The last one wins: it is written when the page is complete.
  for (let node = walker.nextNode() as Comment | null; node; node = walker.nextNode() as Comment | null) {
    const text = node.data.trim();
    if (text.startsWith(INCLUDES_PREFIX) && text.length <= MAX_COMMENT) found = text.slice(INCLUDES_PREFIX.length);
  }
  try {
    const list: unknown = JSON.parse(found ?? "[]");
    return Array.isArray(list) ? list.filter((p): p is string => typeof p === "string").slice(0, MAX_FILES) : [];
  } catch {
    return [];
  }
}

/** The PHP support tells where the web root lies inside the project. */
export function docroot(cookie: string): string | undefined {
  const value = /(?:^|;\s*)vi_docroot=([^;]*)/.exec(cookie)?.[1];
  if (!value) return undefined;
  try {
    return decodeURIComponent(value);
  } catch {
    return undefined;
  }
}

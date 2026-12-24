#!/usr/bin/env node
// Files of a GitHub release, used by .github/workflows/release.yml. No dependencies (needs unzip).
//   release.mjs update-xml <plugin.zip> <https download url>   -> updatePlugins.xml for the IDE's plugin repository
//   release.mjs notes <version>                                -> that version's section of CHANGELOG.md
// Format: https://plugins.jetbrains.com/docs/intellij/custom-plugin-repository.html
import { execFileSync } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { fileURLToPath } from "node:url";

const unzip = (args) => execFileSync("unzip", args, { maxBuffer: 64 * 1024 * 1024, stdio: ["ignore", "pipe", "ignore"] });

// The descriptor as packaged (version and since-build already patched in by Gradle).
function packagedDescriptor(zip) {
  const work = mkdtempSync(join(tmpdir(), "descriptor-"));
  try {
    for (const entry of unzip(["-Z1", zip]).toString().split("\n")) {
      if (!/^[^/]+\/lib\/[^/]+\.jar$/.test(entry)) continue;
      const jar = join(work, "lib.jar");
      writeFileSync(jar, unzip(["-p", zip, entry]));
      if (unzip(["-Z1", jar]).toString().split("\n").includes("META-INF/plugin.xml")) {
        return unzip(["-p", jar, "META-INF/plugin.xml"]).toString();
      }
    }
  } finally {
    rmSync(work, { recursive: true, force: true });
  }
  throw new Error(`no META-INF/plugin.xml in ${zip}`);
}

export function updatePluginsXml(zip, url) {
  if (!/^https:\/\/[^\s"<>&]+$/.test(url)) throw new Error(`download URL must be plain HTTPS: ${url}`);
  const descriptor = packagedDescriptor(zip);
  const find = (pattern, what) => {
    const match = descriptor.match(pattern);
    if (!match) throw new Error(`plugin.xml has no ${what}`);
    return match[1];
  };
  const id = find(/<id>([^<]+)<\/id>/, "id");
  const version = find(/<version>([^<]+)<\/version>/, "version");
  const name = find(/<name>([^<]+)<\/name>/, "name");
  const range = find(/<idea-version\s+([^>]*?)\s*\/?>/, "idea-version");
  const description = find(/<description>([\s\S]*?)<\/description>/, "description").trim();
  return `<?xml version="1.0" encoding="UTF-8"?>
<plugins>
  <plugin id="${id}" url="${url}" version="${version}">
    <idea-version ${range} />
    <name>${name}</name>
    <description>${description}</description>
  </plugin>
</plugins>
`;
}

export function releaseNotes(changelog, version) {
  const section = changelog.split(/^## /m).find((part) => part.startsWith(`${version} `) || part.startsWith(`${version}\n`));
  if (!section) throw new Error(`CHANGELOG.md has no section for ${version}`);
  return `${section.slice(section.indexOf("\n") + 1).trim()}\n`;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const [command, first, second] = process.argv.slice(2);
  if (command === "update-xml") process.stdout.write(updatePluginsXml(first, second));
  else if (command === "notes") {
    process.stdout.write(releaseNotes(readFileSync(new URL("../CHANGELOG.md", import.meta.url), "utf8"), first));
  } else {
    console.error("usage: release.mjs update-xml <zip> <url> | notes <version>");
    process.exit(2);
  }
}

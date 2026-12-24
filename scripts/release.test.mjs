import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { mkdirSync, mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { after, test } from "node:test";
import { fileURLToPath } from "node:url";
import { releaseNotes, updatePluginsXml } from "./release.mjs";

const work = mkdtempSync(join(tmpdir(), "release-test-"));
after(() => rmSync(work, { recursive: true, force: true }));

// Shaped like buildPlugin's output: <name>/lib/*.jar, one of which holds META-INF/plugin.xml.
function pluginZip(pluginXml) {
  const dir = mkdtempSync(join(work, "zip-"));
  mkdirSync(join(dir, "META-INF"));
  mkdirSync(join(dir, "p/lib"), { recursive: true });
  writeFileSync(join(dir, "other.txt"), "x");
  execFileSync("zip", ["-q", "p/lib/a-options.jar", "other.txt"], { cwd: dir });
  writeFileSync(join(dir, "META-INF/plugin.xml"), pluginXml);
  execFileSync("zip", ["-qr", "p/lib/p.jar", "META-INF"], { cwd: dir });
  execFileSync("zip", ["-qr", "p.zip", "p"], { cwd: dir });
  return join(dir, "p.zip");
}

const descriptor = `<idea-plugin>
  <idea-version since-build="262" />
  <version>0.1.0</version>
  <id>example.id</id>
  <name>Visual Inspector</name>
  <description><![CDATA[<p>Navigate &amp; inspect.</p>]]></description>
</idea-plugin>`;

test("update file repeats what the packaged descriptor says", () => {
  const xml = updatePluginsXml(pluginZip(descriptor), "https://example.com/v0.1.0/p.zip");
  assert.match(xml, /^<\?xml version="1.0" encoding="UTF-8"\?>\n<plugins>/);
  assert.match(xml, /<plugin id="example.id" url="https:\/\/example.com\/v0.1.0\/p.zip" version="0.1.0">/);
  assert.match(xml, /<idea-version since-build="262" \/>/);
  assert.match(xml, /<name>Visual Inspector<\/name>/);
  assert.match(xml, /<description><!\[CDATA\[<p>Navigate &amp; inspect.<\/p>\]\]><\/description>/);
});

test("an until-build of the descriptor is kept", () => {
  const limited = descriptor.replace('since-build="262"', 'since-build="262" until-build="263.*"');
  assert.match(updatePluginsXml(pluginZip(limited), "https://e.com/p.zip"), /since-build="262" until-build="263.\*"/);
});

test("refuses a plain HTTP download and a descriptor without a version", () => {
  assert.throws(() => updatePluginsXml(pluginZip(descriptor), "http://example.com/p.zip"), /HTTPS/);
  assert.throws(() => updatePluginsXml(pluginZip(descriptor.replace(/<version>.*<\/version>/, "")), "https://e.com/p.zip"), /version/);
});

test("release notes are only the section of that version", () => {
  const changelog = "# Changelog\n\n## Unreleased\n\n- next\n\n## 0.2.0 (date)\n\n- two\n\n## 0.1.0 (date)\n\n- one\n";
  assert.equal(releaseNotes(changelog, "0.2.0"), "- two\n");
  assert.equal(releaseNotes(changelog, "0.1.0"), "- one\n");
  assert.throws(() => releaseNotes(changelog, "0.3.0"), /0.3.0/);
});

test("workflows publish GitHub releases only, never to the Marketplace, and never for pull requests", () => {
  const dir = fileURLToPath(new URL("../.github/workflows/", import.meta.url));
  for (const file of readdirSync(dir)) {
    assert.doesNotMatch(readFileSync(join(dir, file), "utf8"), /publishPlugin|PUBLISH_TOKEN|marketplace\.jetbrains|plugins\.jetbrains/i, file);
  }
  const release = readFileSync(join(dir, "release.yml"), "utf8");
  assert.match(release, /on:\n  push:\n    tags: \["v\*"\]\n\n/);
  assert.doesNotMatch(release, /pull_request|secrets\./);
});

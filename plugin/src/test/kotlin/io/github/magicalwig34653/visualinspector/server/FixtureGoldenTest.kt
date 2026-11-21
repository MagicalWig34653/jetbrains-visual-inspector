package io.github.magicalwig34653.visualinspector.server

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

/**
 * Pins the injector output for the static-html fixture. The TypeScript overlay tests
 * (browser-extension/src/inspector/inspector.test.ts, "fixture:") load the same golden file, so both
 * languages are tied to identical bytes. If the injector changes on purpose, copy the file written to
 * `plugin/build/golden-actual/` over `test-fixtures/static-html/index.injected.html`.
 */
class FixtureGoldenTest {
    private val fixtures = Path.of(System.getProperty("user.dir")).resolveSibling("test-fixtures/static-html")

    @Test fun injectedFixtureEqualsTheGoldenFileUsedByTheOverlayTests() {
        val source = Files.readString(fixtures.resolve("index.html")).replace("\r\n", "\n")
        val actual = LocationInjector.inject(source, "index.html")
        val golden = Files.readString(fixtures.resolve("index.injected.html"))
        if (actual != golden) {
            val dir = Files.createDirectories(Path.of(System.getProperty("user.dir"), "build", "golden-actual"))
            Files.writeString(dir.resolve("index.injected.html"), actual)
        }
        assertEquals(golden, actual)
    }
}

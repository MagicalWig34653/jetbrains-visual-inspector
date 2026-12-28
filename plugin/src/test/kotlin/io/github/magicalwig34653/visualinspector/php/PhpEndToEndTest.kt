package io.github.magicalwig34653.visualinspector.php

import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.newvfs.impl.VfsRootAccess
import com.intellij.psi.PsiManager
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import io.github.magicalwig34653.visualinspector.action.CopyPhpServerCommandAction
import io.github.magicalwig34653.visualinspector.action.HighlightTarget
import io.github.magicalwig34653.visualinspector.bridge.PageMessageHandler
import java.awt.datatransfer.DataFlavor
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit

/**
 * PHP support end to end: the command the plugin hands out starts a real `php -S` with the bundled prepend
 * script, and every location in the served page is opened and highlighted against real IDE documents.
 * Needs `php` 8+ on PATH; skipped without it, except on CI.
 */
class PhpEndToEndTest : BasePlatformTestCase() {

    fun testActionCopiesTheCommandForThisProject() {
        myFixture.testAction(CopyPhpServerCommandAction())
        val command = CopyPasteManager.getInstance().getContents<String>(DataFlavor.stringFlavor)!!
        assertTrue(command, command.startsWith("php -d "))
        assertTrue(command, command.contains(project.basePath!!))
        val script = Regex("auto_prepend_file=\"([^\"]+)\"").find(command)!!.groupValues[1]
        assertTrue(script, Files.isRegularFile(Path.of(script)))
        assertFalse("the script must live outside the project", script.startsWith(project.basePath!!))
    }

    fun testServedPageNavigatesAndHighlightsInTheIdeDocuments() {
        if (!hasPhp()) {
            assertNull("CI must run this test: no php on PATH", System.getenv("CI"))
            println("SKIPPED PhpEndToEndTest: no php on PATH")
            return
        }
        // A space and an apostrophe in the path prove the shell quoting of the command.
        val tmp = Files.createTempDirectory("vi-php").toRealPath()
        val root = Files.createDirectory(tmp.resolve("o'neill site"))
        VfsRootAccess.allowRootAccess(testRootDisposable, tmp.toString())
        val fixture = Path.of(System.getProperty("user.dir")).resolveSibling("test-fixtures/php-site")
        Files.walk(fixture).use { paths ->
            paths.filter { Files.isRegularFile(it) }.forEach {
                val target = root.resolve(fixture.relativize(it))
                Files.createDirectories(target.parent)
                Files.copy(it, target)
            }
        }
        try {
            val page = serveAndFetch(PhpSupport.command(PhpSupport.install(tmp.resolve("system dir")), root.toString()), root)
            val tags = Regex("<([A-Za-z0-9]+) data-vi-src=\"([^\"]+):(\\d+)\"").findAll(page)
                .map { Triple(it.groupValues[1], it.groupValues[2], it.groupValues[3].toInt()) }.distinct().toList()
            assertEquals(
                setOf("index.php", "partials/header.php", "partials/footer.php", "partials/card.php", "partials/bom.php"),
                tags.map { it.second }.toSet())

            for ((name, path, offset) in tags) {
                var opened: Pair<Path, Int>? = null
                val handler = PageMessageHandler({ root }, { f, o -> opened = f to o }, { _, _, _ -> }, { true })
                val reply = handler.handle("""{"v":1,"type":"navigate","path":"$path","offset":$offset}""").reply
                assertTrue("$path:$offset -> $reply", reply.contains("\"ack\""))

                val file = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(opened!!.first)!!
                val text = FileDocumentManager.getInstance().getDocument(file)!!.charsSequence
                assertTrue("$path:$offset is not <$name", text.substring(opened!!.second).startsWith("<$name"))

                val psi = PsiManager.getInstance(project).findFile(file)!!
                // PhpStorm (-PtestPhpStorm) must exercise its own PHP views, not the plain-text fallback.
                if (System.getProperty("idea.platform.prefix") == "PhpStorm") assertEquals("PHP", psi.fileType.name)
                if (path == "index.php") println("PhpEndToEndTest: ${ApplicationInfo.getInstance().build.productCode}, ${psi.fileType.name}")
                assertEquals("highlight from $path inside <$name", offset, HighlightTarget.tagOffsetAt(psi, offset + 1))
            }
        } finally {
            tmp.toFile().deleteRecursively()
        }
    }

    private fun hasPhp(): Boolean = try {
        ProcessBuilder("php", "-r", "exit(PHP_VERSION_ID >= 80000 ? 0 : 1);").start().waitFor() == 0
    } catch (_: java.io.IOException) {
        false
    }

    /** Runs [command] through a shell, as a user would, in the web root; returns the body of /index.php. */
    private fun serveAndFetch(command: String, webRoot: Path): String {
        val port = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { it.localPort }
        val builder = ProcessBuilder("/bin/sh", "-c", "exec " + command.replace("localhost:8000", "127.0.0.1:$port"))
            .directory(webRoot.toFile())
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD)
        builder.environment().keys.removeIf { it.startsWith("VISUAL_INSPECTOR_") }
        val server = builder.start()
        try {
            val request = HttpRequest.newBuilder(URI("http://127.0.0.1:$port/index.php")).build()
            HttpClient.newHttpClient().use { client ->
                repeat(50) {
                    try {
                        return client.send(request, HttpResponse.BodyHandlers.ofString()).body()
                    } catch (_: java.io.IOException) {
                        Thread.sleep(100)
                    }
                }
            }
            error("php server did not answer: $command")
        } finally {
            server.destroy()
            server.waitFor(5, TimeUnit.SECONDS)
        }
    }
}

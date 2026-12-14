package io.github.magicalwig34653.visualinspector.php

import com.intellij.openapi.util.SystemInfo
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** The prepend script shipped with the plugin (`php-support/`) and the command that runs PHP with it. */
object PhpSupport {
    const val SCRIPT = "visual-inspector-prepend.php"

    /** Writes the bundled script to [dir] (outside the user's project), replacing an older copy. */
    fun install(dir: Path): Path {
        val target = Files.createDirectories(dir).resolve(SCRIPT)
        PhpSupport::class.java.getResourceAsStream("/visualinspector/$SCRIPT")!!.use {
            Files.copy(it, target, StandardCopyOption.REPLACE_EXISTING)
        }
        return target
    }

    /**
     * `php -S` with the script enabled for [projectRoot], to be run by the user in the web root. Ini values
     * only, so the same line works without POSIX environment syntax. The plugin never runs it.
     */
    fun command(script: Path, projectRoot: String): String =
        "php -d ${quote("auto_prepend_file=\"$script\"")} -d visual_inspector.dev=1 " +
            "-d ${quote("visual_inspector.root=\"$projectRoot\"")} -S localhost:8000"

    /** One shell argument: a folder name is not trusted to be free of shell syntax. */
    private fun quote(arg: String) =
        if (SystemInfo.isWindows) "\"" + arg.replace("\"", "\\\"") + "\"" else "'" + arg.replace("'", "'\\''") + "'"
}

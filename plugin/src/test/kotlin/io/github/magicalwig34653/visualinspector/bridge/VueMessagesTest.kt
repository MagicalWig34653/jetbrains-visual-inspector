package io.github.magicalwig34653.visualinspector.bridge

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

/** The messages the Vue E2E test gets out of a real Vue app open the component files of that app. */
class VueMessagesTest {
    private val fixtures = Path.of(System.getProperty("user.dir")).resolveSibling("test-fixtures")

    @Test fun everyMessageFromTheVueAppOpensItsComponent() {
        val golden = JsonParser.parseString(Files.readString(fixtures.resolve("protocol/vue-messages.json"))).asJsonObject
        val opened = mutableListOf<String>()
        val app = fixtures.resolve("vue-site").toRealPath()
        val handler = PageMessageHandler({ app }, { file, offset -> opened += "${app.relativize(file)}:$offset" }, { _, _, _ -> }, { true })

        for ((_, message) in golden.entrySet()) assertTrue(handler.handle(message.asString).reply.contains("\"ack\""))

        assertEquals(listOf("src/components/TodoItem.vue:0", "src/App.vue:0", "src/components/Panel.vue:0"), opened)
    }
}

package com.endroid.frond

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ParserTest {
    private fun error(code: String): String =
        runCatching { Parser.parse(code) }.exceptionOrNull()?.message.orEmpty()

    @Test
    fun expressions() {
        val data = mapOf("battery" to 50.0)
        assertEquals(180.0, Expr.parse("battery * 3.6").eval(data), 0.001)
        assertEquals(7.0, Expr.parse("1 + 2 * 3").eval(data), 0.0)
        assertEquals(1.0, Expr.parse("min(battery, 80) >= 50").eval(data), 0.0)
        assertEquals(0.0, Expr.parse("battery / 0").eval(data), 0.0)
    }

    @Test
    fun specExampleParses() {
        val spec = File("../docs/SPEC.md").readText()
        val widget = Parser.parse(spec.substringAfter("## Example").substringAfter("```json").substringBefore("```"))
        assertEquals(3, widget.layers.size)
    }

    @Test
    fun templatesAndPromptParse() {
        Templates.all.forEach { Parser.parse(it) }
        val prompt = File("../docs/frond-widget/SKILL.md").readText()
        Parser.parse(prompt.substringAfter("## Example").substringAfter("```json").substringBefore("```"))
    }

    @Test
    fun readableErrors() {
        val bad = """{"frond":1,"layers":[{"type":"rect"},{"type":"arc","sweep":"batery"}]}"""
        assertEquals("Layer 2 (arc): \"sweep\": uses unknown value \"batery\"", error(bad))
        assertTrue(error("""{"frond":1,"layers":[{"type":"web"}]}""").contains("not supported yet"))
        assertTrue(error("nope").contains("not valid JSON"))
        assertTrue(error("""{"frond":1,"layers":[{"type":"rect","fill":"red"}]}""").contains("bad color"))
    }
}

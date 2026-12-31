package com.pebble.icons.iconpack

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.io.StringReader

data class AppFilterEntry(
    val componentRaw: String,
    val packageName: String,
    val activityName: String,
    val drawableName: String,
    val isCalendar: Boolean = false,
)

data class ParsedAppFilter(
    val entries: List<AppFilterEntry>,
    val uniqueDrawables: List<String>,
)

object AppFilterParser {
    private val COMPONENT_REGEX = Regex("""ComponentInfo\{([^/}]+)/([^}]+)\}""")

    fun parseComponent(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        val match = COMPONENT_REGEX.find(trimmed)
        if (match != null) {
            val pkg = match.groupValues[1].trim()
            val cls = match.groupValues[2].trim()
            if (pkg.isNotEmpty()) return pkg to cls
        }
        // Fallback: handle plain "pkg/activity"
        if ('/' in trimmed) {
            val parts = trimmed.split('/', limit = 2)
            val pkg = parts[0].removePrefix("ComponentInfo{").trim()
            val cls = parts[1].removeSuffix("}").trim()
            if (pkg.isNotEmpty() && '.' in pkg) return pkg to cls
        }
        return null
    }

    fun parseXmlString(xml: String): ParsedAppFilter {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        return parse(parser)
    }

    fun parseStream(input: InputStream): ParsedAppFilter {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(input, "UTF-8")
        return parse(parser)
    }

    fun parse(parser: XmlPullParser): ParsedAppFilter {
        val entries = mutableListOf<AppFilterEntry>()
        val drawables = LinkedHashSet<String>()
        try {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG) {
                    when (parser.name?.lowercase()) {
                        "item" -> {
                            val component = parser.getAttributeValue(null, "component")?.trim().orEmpty()
                            val drawable = parser.getAttributeValue(null, "drawable")?.trim().orEmpty()
                            if (component.isNotEmpty() && drawable.isNotEmpty()) {
                                val parsed = parseComponent(component)
                                if (parsed != null) {
                                    entries += AppFilterEntry(
                                        componentRaw = "ComponentInfo{${parsed.first}/${parsed.second}}",
                                        packageName = parsed.first,
                                        activityName = parsed.second,
                                        drawableName = drawable,
                                        isCalendar = false,
                                    )
                                    drawables += drawable
                                }
                            }
                        }
                        "calendar" -> {
                            val component = parser.getAttributeValue(null, "component")?.trim().orEmpty()
                            val prefix = parser.getAttributeValue(null, "prefix")?.trim().orEmpty()
                            if (component.isNotEmpty() && prefix.isNotEmpty()) {
                                val parsed = parseComponent(component)
                                if (parsed != null) {
                                    // Represent dynamic calendar with prefix or day-1 fallback
                                    entries += AppFilterEntry(
                                        componentRaw = "ComponentInfo{${parsed.first}/${parsed.second}}",
                                        packageName = parsed.first,
                                        activityName = parsed.second,
                                        drawableName = prefix,
                                        isCalendar = true,
                                    )
                                    drawables += "${prefix}1"
                                }
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
        } catch (_: Exception) {
            // Return whatever valid entries were parsed before malformed tail
        }
        return ParsedAppFilter(entries = entries, uniqueDrawables = drawables.toList())
    }

    fun buildAppFilterXml(items: List<Pair<String, String>>): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("<resources>")
        appendLine("""    <scale factor="1.0" />""")
        val seen = HashSet<String>()
        items.forEach { (component, drawable) ->
            if (component.isNotBlank() && drawable.isNotBlank() && seen.add(component.lowercase())) {
                val safeComp = escapeXml(component)
                val safeDraw = escapeXml(drawable)
                appendLine("""    <item component="$safeComp" drawable="$safeDraw" />""")
            }
        }
        appendLine("</resources>")
    }

    fun buildDrawableXml(drawables: List<String>): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("<resources>")
        appendLine("""    <version>1</version>""")
        appendLine("""    <category title="Pebble Icons" />""")
        drawables.distinct().sorted().forEach { name ->
            appendLine("""    <item drawable="${escapeXml(name)}" />""")
        }
        appendLine("</resources>")
    }

    fun buildIconPackXml(drawables: List<String>): String = buildString {
        appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        appendLine("<resources>")
        appendLine("""    <string-array name="icon_pack" translatable="false">""")
        drawables.distinct().sorted().forEach { name ->
            appendLine("""        <item>${escapeXml(name)}</item>""")
        }
        appendLine("""    </string-array>""")
        appendLine("</resources>")
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
}

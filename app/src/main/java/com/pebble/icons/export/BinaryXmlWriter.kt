package com.pebble.icons.export

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal, standards-compliant Android Binary XML (AXML) encoder.
 * Produces real compiled binary AndroidManifest.xml and res/xml XML files.
 */
object BinaryXmlWriter {
    const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

    // Common android:* attribute resource IDs (from android.R.attr)
    const val ATTR_THEME = 0x01010000
    const val ATTR_LABEL = 0x01010001
    const val ATTR_ICON = 0x01010002
    const val ATTR_NAME = 0x01010003
    const val ATTR_HAS_CODE = 0x0101000c
    const val ATTR_EXPORTED = 0x01010010
    const val ATTR_MIN_SDK_VERSION = 0x0101020c
    const val ATTR_VERSION_CODE = 0x0101021b
    const val ATTR_VERSION_NAME = 0x0101021c
    const val ATTR_TARGET_SDK_VERSION = 0x01010270
    const val ATTR_ALLOW_BACKUP = 0x01010280
    const val ATTR_COMPILE_SDK_VERSION = 0x01010572
    const val ATTR_COMPILE_SDK_VERSION_CODENAME = 0x01010573

    const val TYPE_REFERENCE = 0x01
    const val TYPE_STRING = 0x03
    const val TYPE_INT_DEC = 0x10
    const val TYPE_INT_BOOLEAN = 0x12

    private const val RES_XML_TYPE = 0x0003
    private const val RES_STRING_POOL_TYPE = 0x0001
    private const val RES_XML_RESOURCE_MAP_TYPE = 0x0180
    private const val RES_XML_START_NAMESPACE_TYPE = 0x0100
    private const val RES_XML_END_NAMESPACE_TYPE = 0x0101
    private const val RES_XML_START_ELEMENT_TYPE = 0x0102
    private const val RES_XML_END_ELEMENT_TYPE = 0x0103
    private const val RES_XML_CDATA_TYPE = 0x0104

    data class XmlAttr(
        val namespace: String? = null,
        val name: String,
        val resourceId: Int = 0,
        val rawString: String? = null,
        val valueType: Int,
        val valueData: Int = 0,
    )

    class Node(
        val tag: String,
        val attrs: List<XmlAttr> = emptyList(),
        val children: List<Node> = emptyList(),
        val text: String? = null,
    )

    fun encode(root: Node, useAndroidNamespace: Boolean = true): ByteArray {
        val attrResMap = LinkedHashMap<String, Int>()
        val otherStrings = LinkedHashSet<String>()

        fun collect(node: Node) {
            for (attr in node.attrs) {
                if (attr.resourceId != 0 && attr.namespace == ANDROID_NS) {
                    attrResMap.putIfAbsent(attr.name, attr.resourceId)
                }
            }
            for (child in node.children) collect(child)
        }
        collect(root)

        val orderedStrings = mutableListOf<String>()
        val resIds = IntArray(attrResMap.size)
        var idx = 0
        for ((name, resId) in attrResMap) {
            orderedStrings += name
            resIds[idx++] = resId
        }

        fun addString(s: String) {
            if (s !in attrResMap && s !in otherStrings) otherStrings += s
        }

        if (useAndroidNamespace) {
            addString("android")
            addString(ANDROID_NS)
        }

        fun collectStrings(node: Node) {
            addString(node.tag)
            for (attr in node.attrs) {
                if (attr.namespace != null) addString(attr.namespace)
                addString(attr.name)
                if (attr.rawString != null) addString(attr.rawString)
            }
            if (!node.text.isNullOrEmpty()) addString(node.text)
            for (child in node.children) collectStrings(child)
        }
        collectStrings(root)
        orderedStrings.addAll(otherStrings)

        val stringIndex = HashMap<String, Int>(orderedStrings.size)
        orderedStrings.forEachIndexed { i, s -> stringIndex[s] = i }

        val bodyOut = ByteArrayOutputStream()
        // String pool chunk
        bodyOut.write(buildUtf16StringPool(orderedStrings))
        // Resource map chunk
        if (resIds.isNotEmpty()) {
            val mapBuf = ByteBuffer.allocate(8 + resIds.size * 4).order(ByteOrder.LITTLE_ENDIAN)
            mapBuf.putShort(RES_XML_RESOURCE_MAP_TYPE.toShort())
            mapBuf.putShort(8.toShort())
            mapBuf.putInt(8 + resIds.size * 4)
            resIds.forEach { mapBuf.putInt(it) }
            bodyOut.write(mapBuf.array())
        }

        val nsPrefixIdx = if (useAndroidNamespace) stringIndex["android"]!! else -1
        val nsUriIdx = if (useAndroidNamespace) stringIndex[ANDROID_NS]!! else -1

        if (useAndroidNamespace) {
            val buf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            buf.putShort(RES_XML_START_NAMESPACE_TYPE.toShort())
            buf.putShort(16.toShort())
            buf.putInt(24)
            buf.putInt(1) // lineNumber
            buf.putInt(-1) // comment
            buf.putInt(nsPrefixIdx)
            buf.putInt(nsUriIdx)
            bodyOut.write(buf.array())
        }

        var line = 2
        fun writeNode(node: Node) {
            val myLine = line++
            val attrs = node.attrs.sortedWith(compareBy({ if (it.resourceId != 0) 0 else 1 }, { it.resourceId }, { it.name }))
            val chunkSize = 36 + attrs.size * 20
            val startBuf = ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN)
            startBuf.putShort(RES_XML_START_ELEMENT_TYPE.toShort())
            startBuf.putShort(16.toShort())
            startBuf.putInt(chunkSize)
            startBuf.putInt(myLine)
            startBuf.putInt(-1)
            startBuf.putInt(-1) // element namespace
            startBuf.putInt(stringIndex[node.tag]!!)
            startBuf.putShort(20.toShort()) // attributeStart
            startBuf.putShort(20.toShort()) // attributeSize
            startBuf.putShort(attrs.size.toShort())
            startBuf.putShort(0.toShort()) // idIndex
            startBuf.putShort(0.toShort()) // classIndex
            startBuf.putShort(0.toShort()) // styleIndex

            for (attr in attrs) {
                startBuf.putInt(if (attr.namespace != null) stringIndex[attr.namespace]!! else -1)
                startBuf.putInt(stringIndex[attr.name]!!)
                val rawIdx = if (attr.rawString != null) stringIndex[attr.rawString]!! else -1
                startBuf.putInt(rawIdx)
                startBuf.putShort(8.toShort()) // Res_value.size
                startBuf.put(0.toByte()) // res0
                startBuf.put(attr.valueType.toByte())
                val data = if (attr.valueType == TYPE_STRING && attr.rawString != null) rawIdx else attr.valueData
                startBuf.putInt(data)
            }
            bodyOut.write(startBuf.array())

            if (!node.text.isNullOrEmpty()) {
                val cdataBuf = ByteBuffer.allocate(28).order(ByteOrder.LITTLE_ENDIAN)
                cdataBuf.putShort(RES_XML_CDATA_TYPE.toShort())
                cdataBuf.putShort(16.toShort())
                cdataBuf.putInt(28)
                cdataBuf.putInt(myLine)
                cdataBuf.putInt(-1) // comment
                cdataBuf.putInt(stringIndex[node.text]!!)
                cdataBuf.putShort(8.toShort()) // Res_value.size
                cdataBuf.put(0.toByte()) // res0
                cdataBuf.put(0.toByte()) // TYPE_NULL
                cdataBuf.putInt(0)
                bodyOut.write(cdataBuf.array())
            }

            for (child in node.children) writeNode(child)

            val endBuf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            endBuf.putShort(RES_XML_END_ELEMENT_TYPE.toShort())
            endBuf.putShort(16.toShort())
            endBuf.putInt(24)
            endBuf.putInt(myLine)
            endBuf.putInt(-1)
            endBuf.putInt(-1)
            endBuf.putInt(stringIndex[node.tag]!!)
            bodyOut.write(endBuf.array())
        }

        writeNode(root)

        if (useAndroidNamespace) {
            val buf = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            buf.putShort(RES_XML_END_NAMESPACE_TYPE.toShort())
            buf.putShort(16.toShort())
            buf.putInt(24)
            buf.putInt(line)
            buf.putInt(-1)
            buf.putInt(nsPrefixIdx)
            buf.putInt(nsUriIdx)
            bodyOut.write(buf.array())
        }

        val body = bodyOut.toByteArray()
        val totalSize = 8 + body.size
        val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        out.putShort(RES_XML_TYPE.toShort())
        out.putShort(8.toShort())
        out.putInt(totalSize)
        out.put(body)
        return out.array()
    }

    internal fun buildUtf16StringPool(strings: List<String>): ByteArray {
        val offsets = IntArray(strings.size)
        val dataOut = ByteArrayOutputStream()
        for (i in strings.indices) {
            offsets[i] = dataOut.size()
            val s = strings[i]
            val utf16 = s.toByteArray(Charsets.UTF_16LE)
            val charLen = s.length
            if (charLen >= 0x8000) {
                val high = ((charLen shr 16) and 0x7FFF) or 0x8000
                val low = charLen and 0xFFFF
                dataOut.write(byteArrayOf((high and 0xFF).toByte(), (high shr 8).toByte(), (low and 0xFF).toByte(), (low shr 8).toByte()))
            } else {
                dataOut.write(byteArrayOf((charLen and 0xFF).toByte(), (charLen shr 8).toByte()))
            }
            dataOut.write(utf16)
            dataOut.write(byteArrayOf(0, 0)) // null terminator
        }
        // Pad string data to 4-byte boundary
        while (dataOut.size() % 4 != 0) dataOut.write(0)
        val data = dataOut.toByteArray()
        val headerSize = 28
        val stringsStart = headerSize + strings.size * 4
        val chunkSize = stringsStart + data.size

        val buf = ByteBuffer.allocate(chunkSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.putShort(RES_STRING_POOL_TYPE.toShort())
        buf.putShort(headerSize.toShort())
        buf.putInt(chunkSize)
        buf.putInt(strings.size)
        buf.putInt(0) // styleCount
        buf.putInt(0) // flags (UTF-16LE)
        buf.putInt(stringsStart)
        buf.putInt(0) // stylesStart
        offsets.forEach { buf.putInt(it) }
        buf.put(data)
        return buf.array()
    }
}

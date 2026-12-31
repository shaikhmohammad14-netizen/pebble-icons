package com.pebble.icons.export

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal, standards-compliant Android resources.arsc table encoder.
 * Maps package 0x7f types:
 *  - 0x7f01xxxx : drawable (ic_pack_logo + every exported icon slug)
 *  - 0x7f02xxxx : xml (appfilter, drawable, icon_pack)
 *  - 0x7f03xxxx : string (app_name)
 */
object ResourcesArscWriter {
    private const val RES_TABLE_TYPE = 0x0002
    private const val RES_TABLE_PACKAGE_TYPE = 0x0200
    private const val RES_TABLE_TYPE_SPEC_TYPE = 0x0202
    private const val RES_TABLE_TYPE_TYPE = 0x0201
    private const val TYPE_STRING = 0x03

    data class ResourceEntry(
        val name: String,
        val value: String,
    )

    data class BuiltResources(
        val arscBytes: ByteArray,
        val drawableIds: Map<String, Int>,
        val xmlIds: Map<String, Int>,
        val stringIds: Map<String, Int>,
    )

    fun build(
        packageName: String,
        drawables: List<ResourceEntry>,
        xmls: List<ResourceEntry>,
        strings: List<ResourceEntry>,
    ): BuiltResources {
        // Global string pool holds every entry value (paths and string literals)
        val globalStrings = mutableListOf<String>()
        val globalIndex = HashMap<String, Int>()
        fun internGlobal(s: String): Int = globalIndex.getOrPut(s) {
            val id = globalStrings.size
            globalStrings += s
            id
        }

        // Type names (1-based IDs: drawable=1, xml=2, string=3)
        val typeNames = listOf("drawable", "xml", "string")

        // Key string pool holds every entry name across all types
        val keyStrings = mutableListOf<String>()
        val keyIndex = HashMap<String, Int>()
        fun internKey(s: String): Int = keyIndex.getOrPut(s) {
            val id = keyStrings.size
            keyStrings += s
            id
        }

        val drawableIds = LinkedHashMap<String, Int>()
        val xmlIds = LinkedHashMap<String, Int>()
        val stringIds = LinkedHashMap<String, Int>()

        drawables.forEachIndexed { idx, e ->
            internKey(e.name)
            internGlobal(e.value)
            drawableIds[e.name] = 0x7f010000 or idx
        }
        xmls.forEachIndexed { idx, e ->
            internKey(e.name)
            internGlobal(e.value)
            xmlIds[e.name] = 0x7f020000 or idx
        }
        strings.forEachIndexed { idx, e ->
            internKey(e.name)
            internGlobal(e.value)
            stringIds[e.name] = 0x7f030000 or idx
        }

        val globalPool = BinaryXmlWriter.buildUtf16StringPool(globalStrings)
        val typePool = BinaryXmlWriter.buildUtf16StringPool(typeNames)
        val keyPool = BinaryXmlWriter.buildUtf16StringPool(keyStrings)

        // CRITICAL FIX: ACONFIGURATION_DENSITY_NONE (0xFFFF = nodpi).
        // Previously density was left at 0 (DENSITY_DEFAULT = 160 dpi mdpi), causing
        // Android on high-DPI phones (e.g. Vivo V70 Elite ~480-560 dpi) to upscale
        // every 256px PNG by 3x-3.5x and crop everything except the top-left corner.
        val densityNone = 0xFFFF

        val typeChunksOut = ByteArrayOutputStream()
        fun writeType(typeId: Int, entries: List<ResourceEntry>, density: Int = 0) {
            // ResTable_typeSpec (headerSize = 16)
            val specSize = 16 + entries.size * 4
            val specBuf = ByteBuffer.allocate(specSize).order(ByteOrder.LITTLE_ENDIAN)
            specBuf.putShort(RES_TABLE_TYPE_SPEC_TYPE.toShort())
            specBuf.putShort(16.toShort())
            specBuf.putInt(specSize)
            specBuf.put(typeId.toByte())
            specBuf.put(0.toByte()) // res0
            specBuf.putShort(0.toShort()) // res1
            specBuf.putInt(entries.size)
            repeat(entries.size) { specBuf.putInt(0) }
            typeChunksOut.write(specBuf.array())

            // ResTable_type (headerSize = 84 with 64-byte ResTable_config)
            val headerSize = 84
            val offsetsSize = entries.size * 4
            val entriesStart = headerSize + offsetsSize
            val entriesDataSize = entries.size * 16 // 8-byte entry + 8-byte value
            val typeChunkSize = entriesStart + entriesDataSize
            val typeBuf = ByteBuffer.allocate(typeChunkSize).order(ByteOrder.LITTLE_ENDIAN)
            typeBuf.putShort(RES_TABLE_TYPE_TYPE.toShort())
            typeBuf.putShort(headerSize.toShort())
            typeBuf.putInt(typeChunkSize)
            typeBuf.put(typeId.toByte())
            typeBuf.put(0.toByte()) // flags
            typeBuf.putShort(0.toShort()) // reserved
            typeBuf.putInt(entries.size)
            typeBuf.putInt(entriesStart)
            // 64-byte ResTable_config:
            //   offset 0..3   : size = 64
            //   offset 4..11  : imsi, locale = 0
            //   offset 12..13 : orientation, touchscreen = 0
            //   offset 14..15 : density (uint16 LE) = 0xFFFF for nodpi drawables, 0 for default
            val config = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN)
            config.putInt(0, 64)
            config.putShort(14, density.toShort())
            typeBuf.put(config.array())
            // Offsets
            for (i in entries.indices) typeBuf.putInt(i * 16)
            // Entries
            for (entry in entries) {
                typeBuf.putShort(8.toShort()) // ResTable_entry.size
                typeBuf.putShort(0.toShort()) // flags (non-complex)
                typeBuf.putInt(internKey(entry.name))
                typeBuf.putShort(8.toShort()) // Res_value.size
                typeBuf.put(0.toByte()) // res0
                typeBuf.put(TYPE_STRING.toByte())
                typeBuf.putInt(internGlobal(entry.value))
            }
            typeChunksOut.write(typeBuf.array())
        }

        writeType(1, drawables, density = densityNone)
        writeType(2, xmls, density = 0)
        writeType(3, strings, density = 0)

        val typeChunks = typeChunksOut.toByteArray()
        val pkgHeaderSize = 288
        val typeStringsOffset = pkgHeaderSize
        val keyStringsOffset = typeStringsOffset + typePool.size
        val pkgChunkSize = pkgHeaderSize + typePool.size + keyPool.size + typeChunks.size

        val pkgBuf = ByteBuffer.allocate(pkgChunkSize).order(ByteOrder.LITTLE_ENDIAN)
        pkgBuf.putShort(RES_TABLE_PACKAGE_TYPE.toShort())
        pkgBuf.putShort(pkgHeaderSize.toShort())
        pkgBuf.putInt(pkgChunkSize)
        pkgBuf.putInt(0x7f) // package id
        // name: char16_t[128] = 256 bytes
        val nameChars = ByteArray(256)
        val encodedName = packageName.toByteArray(Charsets.UTF_16LE)
        System.arraycopy(encodedName, 0, nameChars, 0, minOf(encodedName.size, 254))
        pkgBuf.put(nameChars)
        pkgBuf.putInt(typeStringsOffset)
        pkgBuf.putInt(typeNames.size) // lastPublicType
        pkgBuf.putInt(keyStringsOffset)
        pkgBuf.putInt(keyStrings.size) // lastPublicKey
        pkgBuf.putInt(0) // typeIdOffset
        pkgBuf.put(typePool)
        pkgBuf.put(keyPool)
        pkgBuf.put(typeChunks)

        val pkgBytes = pkgBuf.array()
        val totalSize = 12 + globalPool.size + pkgBytes.size
        val out = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)
        out.putShort(RES_TABLE_TYPE.toShort())
        out.putShort(12.toShort())
        out.putInt(totalSize)
        out.putInt(1) // packageCount
        out.put(globalPool)
        out.put(pkgBytes)

        return BuiltResources(
            arscBytes = out.array(),
            drawableIds = drawableIds,
            xmlIds = xmlIds,
            stringIds = stringIds,
        )
    }
}

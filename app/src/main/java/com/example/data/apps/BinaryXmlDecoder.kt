package com.example.data.apps

import com.example.model.DecompiledManifestHighlights
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * High-speed Android Binary XML (AXML / ResXMLTree) decoder.
 * Uses direct little-endian ByteBuffer indexing for minimal allocations.
 */
object BinaryXmlDecoder {

    private const val CHUNK_XML = 0x0003
    private const val CHUNK_STRING_POOL = 0x0001
    private const val CHUNK_RESOURCE_MAP = 0x0180
    private const val CHUNK_START_NAMESPACE = 0x0100
    private const val CHUNK_END_NAMESPACE = 0x0101
    private const val CHUNK_START_ELEMENT = 0x0102
    private const val CHUNK_END_ELEMENT = 0x0103
    private const val CHUNK_CDATA = 0x0104

    private const val UTF8_FLAG = 0x00000100

    private const val TYPE_NULL = 0x00
    private const val TYPE_REFERENCE = 0x01
    private const val TYPE_ATTRIBUTE = 0x02
    private const val TYPE_STRING = 0x03
    private const val TYPE_FLOAT = 0x04
    private const val TYPE_DIMENSION = 0x05
    private const val TYPE_FRACTION = 0x06
    private const val TYPE_INT_DEC = 0x10
    private const val TYPE_INT_HEX = 0x11
    private const val TYPE_INT_BOOLEAN = 0x12
    private const val TYPE_FIRST_COLOR_INT = 0x1c
    private const val TYPE_LAST_COLOR_INT = 0x1f

    fun isBinaryXml(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        val type = (bytes[0].toInt() and 0xFF) or ((bytes[1].toInt() and 0xFF) shl 8)
        return type == CHUNK_XML
    }

    fun decodeXml(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        if (!isBinaryXml(bytes)) {
            val text = bytes.toString(StandardCharsets.UTF_8).trimStart('\uFEFF')
            if (text.trimStart().startsWith("<")) return text
            return text
        }
        return parseBinaryXml(bytes).first
    }

    fun decodeManifest(bytes: ByteArray): Pair<String, DecompiledManifestHighlights> {
        if (bytes.isEmpty()) {
            return "" to emptyHighlights()
        }
        if (!isBinaryXml(bytes)) {
            val text = bytes.toString(StandardCharsets.UTF_8).trimStart('\uFEFF')
            return text to emptyHighlights()
        }
        return parseBinaryXml(bytes)
    }

    private fun emptyHighlights() = DecompiledManifestHighlights(
        packageName = null,
        versionName = null,
        versionCode = null,
        minSdk = null,
        targetSdk = null,
        permissions = emptyList(),
        activities = emptyList(),
        services = emptyList(),
        receivers = emptyList(),
        providers = emptyList()
    )

    private fun parseBinaryXml(bytes: ByteArray): Pair<String, DecompiledManifestHighlights> {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (bytes.size < 8) return "" to emptyHighlights()

        val rootType = buf.short.toInt() and 0xFFFF
        val rootHeaderSize = buf.short.toInt() and 0xFFFF
        val rootTotalSize = buf.int.coerceIn(0, bytes.size)
        if (rootType != CHUNK_XML) {
            return bytes.toString(StandardCharsets.UTF_8) to emptyHighlights()
        }

        var strings: Array<String> = emptyArray()
        var resourceIds = IntArray(0)
        val namespaces = linkedMapOf<String, String>() // uri -> prefix
        val pendingNamespaces = mutableListOf<Pair<String, String>>() // prefix to uri
        val sb = StringBuilder(bytes.size.coerceAtLeast(1024) * 2)
        sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")

        var pkgName: String? = null
        var versionName: String? = null
        var versionCode: String? = null
        var minSdk: String? = null
        var targetSdk: String? = null
        val permissions = linkedSetOf<String>()
        val activities = linkedSetOf<String>()
        val services = linkedSetOf<String>()
        val receivers = linkedSetOf<String>()
        val providers = linkedSetOf<String>()

        var indent = 0
        var offset = rootHeaderSize

        while (offset >= 0 && offset.toLong() + 8L <= rootTotalSize.toLong()) {
            buf.position(offset)
            val chunkType = buf.short.toInt() and 0xFFFF
            val headerSize = buf.short.toInt() and 0xFFFF
            val chunkSize = buf.int
            val chunkEndLong = offset.toLong() + chunkSize.toLong()
            if (chunkSize < 8 || chunkEndLong > rootTotalSize.toLong()) break

            when (chunkType) {
                CHUNK_STRING_POOL -> {
                    strings = parseStringPool(buf, offset, headerSize)
                }

                CHUNK_RESOURCE_MAP -> {
                    val dataStartLong = offset.toLong() + headerSize.toLong()
                    val resCount = ((chunkSize - headerSize) / 4).coerceAtLeast(0)
                    if (dataStartLong >= 0L && dataStartLong + resCount.toLong() * 4L <= rootTotalSize.toLong()) {
                        buf.position(dataStartLong.toInt())
                        resourceIds = IntArray(resCount) { buf.int }
                    }
                }

                CHUNK_START_NAMESPACE -> {
                    if (offset.toLong() + headerSize.toLong() + 8L <= rootTotalSize.toLong()) {
                        buf.position(offset + headerSize)
                        val prefixIdx = buf.int
                        val uriIdx = buf.int
                        val prefix = strings.getOrNull(prefixIdx).orEmpty()
                        val uri = strings.getOrNull(uriIdx).orEmpty()
                        if (uri.isNotEmpty()) {
                            namespaces[uri] = prefix
                            pendingNamespaces.add(prefix to uri)
                        }
                    }
                }

                CHUNK_END_NAMESPACE -> {
                    // Namespace scope closes
                }

                CHUNK_START_ELEMENT -> {
                    if (offset.toLong() + headerSize.toLong() + 20L <= rootTotalSize.toLong()) {
                        buf.position(offset + headerSize)
                        val nsIdx = buf.int
                        val nameIdx = buf.int
                        val attrStart = (buf.short.toInt() and 0xFFFF).coerceAtLeast(20)
                        val attrSize = (buf.short.toInt() and 0xFFFF).coerceAtLeast(20)
                        val attrCount = buf.short.toInt() and 0xFFFF
                        /* idIndex = */ buf.short
                        /* classIndex = */ buf.short
                        /* styleIndex = */ buf.short

                        val tagName = strings.getOrNull(nameIdx) ?: "node"
                        val tagPrefix = resolvePrefix(strings.getOrNull(nsIdx), namespaces)
                        val fullTag = if (tagPrefix.isNullOrEmpty()) tagName else "$tagPrefix:$tagName"

                        appendIndent(sb, indent)
                        sb.append('<').append(fullTag)

                        if (pendingNamespaces.isNotEmpty()) {
                            pendingNamespaces.forEach { (prefix, uri) ->
                                sb.append(' ')
                                if (prefix.isEmpty()) {
                                    sb.append("xmlns=\"").append(escapeXml(uri)).append('"')
                                } else {
                                    sb.append("xmlns:").append(prefix).append("=\"").append(escapeXml(uri)).append('"')
                                }
                            }
                            pendingNamespaces.clear()
                        }

                        var attrNameValue: String? = null
                        val attrBase = offset + headerSize + attrStart
                        for (i in 0 until attrCount) {
                            val aOffLong = attrBase.toLong() + i.toLong() * attrSize.toLong()
                            if (aOffLong + 20L > (offset + chunkSize).toLong()) break
                            val aOff = aOffLong.toInt()
                            buf.position(aOff)
                            val aNsIdx = buf.int
                            val aNameIdx = buf.int
                            val aRawValueIdx = buf.int
                            /* valueSize = */ buf.short
                            /* res0 = */ buf.get()
                            val valueType = buf.get().toInt() and 0xFF
                            val valueData = buf.int

                            val aName = resolveAttributeName(aNameIdx, i, strings, resourceIds)
                            val aPrefix = resolvePrefix(strings.getOrNull(aNsIdx), namespaces)
                                ?: if (aNameIdx in resourceIds.indices && (resourceIds[aNameIdx] ushr 24) == 0x01) {
                                    "android"
                                } else {
                                    null
                                }
                            val fullAttrName = if (aPrefix.isNullOrEmpty()) aName else "$aPrefix:$aName"
                            val attrValue = formatAttributeValue(
                                valueType = valueType,
                                valueData = valueData,
                                rawValueIdx = aRawValueIdx,
                                strings = strings
                            )

                            sb.append('\n')
                            appendIndent(sb, indent + 1)
                            sb.append(fullAttrName).append("=\"").append(escapeXml(attrValue)).append('"')

                            // Collect manifest highlights quickly in the same single pass
                            when (tagName) {
                                "manifest" -> when (aName) {
                                    "package" -> pkgName = attrValue
                                    "versionName" -> versionName = attrValue
                                    "versionCode" -> versionCode = attrValue
                                }
                                "uses-sdk" -> when (aName) {
                                    "minSdkVersion" -> minSdk = attrValue
                                    "targetSdkVersion" -> targetSdk = attrValue
                                }
                                "uses-permission", "uses-permission-sdk-23" -> {
                                    if (aName == "name") permissions.add(attrValue)
                                }
                                "activity", "activity-alias", "service", "receiver", "provider" -> {
                                    if (aName == "name") attrNameValue = attrValue
                                }
                            }
                        }

                        when (tagName) {
                            "activity", "activity-alias" -> attrNameValue?.let { activities.add(it) }
                            "service" -> attrNameValue?.let { services.add(it) }
                            "receiver" -> attrNameValue?.let { receivers.add(it) }
                            "provider" -> attrNameValue?.let { providers.add(it) }
                        }

                        sb.append(">\n")
                        indent = (indent + 1).coerceAtMost(64)
                    }
                }

                CHUNK_END_ELEMENT -> {
                    if (offset.toLong() + headerSize.toLong() + 8L <= rootTotalSize.toLong()) {
                        buf.position(offset + headerSize)
                        val nsIdx = buf.int
                        val nameIdx = buf.int
                        indent = (indent - 1).coerceAtLeast(0)
                        val tagName = strings.getOrNull(nameIdx) ?: "node"
                        val tagPrefix = resolvePrefix(strings.getOrNull(nsIdx), namespaces)
                        val fullTag = if (tagPrefix.isNullOrEmpty()) tagName else "$tagPrefix:$tagName"
                        appendIndent(sb, indent)
                        sb.append("</").append(fullTag).append(">\n")
                    }
                }

                CHUNK_CDATA -> {
                    if (offset.toLong() + headerSize.toLong() + 4L <= rootTotalSize.toLong()) {
                        buf.position(offset + headerSize)
                        val dataIdx = buf.int
                        val cdata = strings.getOrNull(dataIdx)
                        if (!cdata.isNullOrBlank()) {
                            appendIndent(sb, indent)
                            sb.append(escapeXml(cdata)).append('\n')
                        }
                    }
                }
            }

            offset += chunkSize
        }

        val highlights = DecompiledManifestHighlights(
            packageName = pkgName,
            versionName = versionName,
            versionCode = versionCode,
            minSdk = minSdk,
            targetSdk = targetSdk,
            permissions = permissions.toList(),
            activities = activities.toList(),
            services = services.toList(),
            receivers = receivers.toList(),
            providers = providers.toList()
        )
        return sb.toString() to highlights
    }

    private fun parseStringPool(buf: ByteBuffer, chunkOffset: Int, headerSize: Int): Array<String> {
        if (chunkOffset + 28 > buf.limit()) return emptyArray()
        buf.position(chunkOffset + 8)
        val stringCount = buf.int.coerceAtLeast(0)
        /* styleCount = */ buf.int
        val flags = buf.int
        val stringsStart = buf.int
        /* stylesStart = */ buf.int

        if (stringCount == 0) return emptyArray()
        val isUtf8 = (flags and UTF8_FLAG) != 0
        val offsetsBase = chunkOffset.toLong() + headerSize.toLong()
        val dataBase = chunkOffset.toLong() + stringsStart.toLong()
        val limit = buf.limit()
        val safeCount = minOf(stringCount, ((limit - offsetsBase) / 4L).coerceAtLeast(0L).toInt())

        return Array(safeCount) { idx ->
            val offPosLong = offsetsBase + idx.toLong() * 4L
            if (offPosLong < 0L || offPosLong + 4L > limit.toLong()) return@Array ""
            val strRelOffset = buf.getInt(offPosLong.toInt())
            val strPosLong = dataBase + strRelOffset.toLong()
            if (strPosLong < 0L || strPosLong >= limit.toLong()) return@Array ""
            val strPos = strPosLong.toInt()
            if (isUtf8) readUtf8String(buf, strPos, limit) else readUtf16String(buf, strPos, limit)
        }
    }

    private fun readUtf8String(buf: ByteBuffer, startPos: Int, limit: Int): String {
        var pos = startPos
        // Skip UTF-16 length (1 or 2 bytes)
        if (pos >= limit) return ""
        val first = buf.get(pos++).toInt() and 0xFF
        if ((first and 0x80) != 0 && pos < limit) pos++

        // Read UTF-8 byte length (1 or 2 bytes)
        if (pos >= limit) return ""
        var byteLen = buf.get(pos++).toInt() and 0xFF
        if ((byteLen and 0x80) != 0 && pos < limit) {
            byteLen = ((byteLen and 0x7F) shl 8) or (buf.get(pos++).toInt() and 0xFF)
        }
        val safeLen = byteLen.coerceIn(0, (limit - pos).coerceAtLeast(0))
        val out = ByteArray(safeLen)
        buf.position(pos)
        buf.get(out, 0, safeLen)
        return String(out, StandardCharsets.UTF_8)
    }

    private fun readUtf16String(buf: ByteBuffer, startPos: Int, limit: Int): String {
        var pos = startPos
        if (pos + 2 > limit) return ""
        var charLen = buf.getShort(pos).toInt() and 0xFFFF
        pos += 2
        if ((charLen and 0x8000) != 0 && pos + 2 <= limit) {
            charLen = ((charLen and 0x7FFF) shl 16) or (buf.getShort(pos).toInt() and 0xFFFF)
            pos += 2
        }
        val maxChars = ((limit - pos) / 2).coerceAtLeast(0)
        val safeChars = charLen.coerceIn(0, maxChars)
        val chars = CharArray(safeChars)
        for (i in 0 until safeChars) {
            chars[i] = (buf.getShort(pos + i * 2).toInt() and 0xFFFF).toChar()
        }
        return String(chars)
    }

    private fun resolvePrefix(uri: String?, namespaces: Map<String, String>): String? {
        if (uri.isNullOrEmpty()) return null
        return namespaces[uri] ?: if (uri == "http://schemas.android.com/apk/res/android") "android" else null
    }

    private fun formatAttributeValue(
        valueType: Int,
        valueData: Int,
        rawValueIdx: Int,
        strings: Array<String>
    ): String {
        if (valueType == TYPE_STRING) {
            return strings.getOrNull(valueData) ?: strings.getOrNull(rawValueIdx) ?: ""
        }
        if (rawValueIdx >= 0 && rawValueIdx < strings.size) {
            val raw = strings[rawValueIdx]
            if (raw.isNotEmpty() && valueType == TYPE_NULL) return raw
        }
        return when (valueType) {
            TYPE_NULL -> ""
            TYPE_REFERENCE -> {
                if ((valueData ushr 24) == 0x01) {
                    "@android:0x${valueData.toUInt().toString(16)}"
                } else {
                    "@0x${valueData.toUInt().toString(16).padStart(8, '0')}"
                }
            }
            TYPE_ATTRIBUTE -> "?0x${valueData.toUInt().toString(16).padStart(8, '0')}"
            TYPE_FLOAT -> java.lang.Float.intBitsToFloat(valueData).toString()
            TYPE_DIMENSION -> formatComplex(valueData, isFraction = false)
            TYPE_FRACTION -> formatComplex(valueData, isFraction = true)
            TYPE_INT_DEC -> valueData.toString()
            TYPE_INT_HEX -> "0x${valueData.toUInt().toString(16)}"
            TYPE_INT_BOOLEAN -> if (valueData != 0) "true" else "false"
            in TYPE_FIRST_COLOR_INT..TYPE_LAST_COLOR_INT ->
                "#${valueData.toUInt().toString(16).padStart(8, '0').uppercase()}"
            else -> "0x${valueData.toUInt().toString(16)}"
        }
    }

    private fun formatComplex(data: Int, isFraction: Boolean): String {
        val mantissa = (data and 0xFFFFFF00.toInt()) shr 8
        val radix = (data shr 4) and 0x03
        val radixMultipliers = floatArrayOf(1f, 1f / 128f, 1f / 32768f, 1f / 8388608f)
        val value = mantissa * radixMultipliers[radix]
        val unitIdx = data and 0x0F
        val unit = if (isFraction) {
            when (unitIdx) {
                0 -> "%"
                1 -> "%p"
                else -> ""
            }
        } else {
            when (unitIdx) {
                0 -> "px"
                1 -> "dp"
                2 -> "sp"
                3 -> "pt"
                4 -> "in"
                5 -> "mm"
                else -> ""
            }
        }
        val formatted = if (value == value.toLong().toFloat()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
        return "$formatted$unit"
    }

    private fun appendIndent(sb: StringBuilder, indent: Int) {
        repeat(indent) { sb.append("    ") }
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun resolveAttributeName(
        nameIdx: Int,
        attrPosition: Int,
        strings: Array<String>,
        resourceIds: IntArray
    ): String {
        val pooled = strings.getOrNull(nameIdx)?.takeIf { it.isNotBlank() }
        if (pooled != null) return pooled
        val resId = resourceIds.getOrNull(nameIdx) ?: return "attr$attrPosition"
        return ANDROID_ATTR_NAMES[resId] ?: "attr_0x${resId.toUInt().toString(16)}"
    }

    private val ANDROID_ATTR_NAMES = mapOf(
        0x01010000 to "theme",
        0x01010001 to "label",
        0x01010002 to "icon",
        0x01010003 to "name",
        0x01010004 to "manageSpaceActivity",
        0x01010006 to "permission",
        0x0101000e to "debuggable",
        0x0101000f to "enabled",
        0x01010010 to "exported",
        0x01010011 to "process",
        0x01010012 to "taskAffinity",
        0x01010014 to "text",
        0x01010018 to "authorities",
        0x01010019 to "syncable",
        0x0101001a to "initOrder",
        0x0101001b to "grantUriPermissions",
        0x0101001c to "priority",
        0x0101001d to "launchMode",
        0x0101001e to "screenOrientation",
        0x0101001f to "configChanges",
        0x01010020 to "description",
        0x01010024 to "value",
        0x01010025 to "resource",
        0x0101002a to "scheme",
        0x0101002b to "host",
        0x0101002c to "port",
        0x0101002d to "path",
        0x010100d0 to "id",
        0x010100f4 to "layout_width",
        0x010100f5 to "layout_height",
        0x0101020c to "minSdkVersion",
        0x0101021b to "versionCode",
        0x0101021c to "versionName",
        0x0101022b to "allowBackup",
        0x0101026f to "hardwareAccelerated",
        0x01010270 to "targetSdkVersion",
        0x01010280 to "allowClearUserData",
        0x01010281 to "largeHeap",
        0x010103af to "supportsRtl",
        0x010103f2 to "usesCleartextTraffic",
        0x010104ec to "roundIcon",
        0x0101054e to "compileSdkVersion",
        0x01010572 to "appComponentFactory",
        0x01010603 to "requestLegacyExternalStorage"
    )
}

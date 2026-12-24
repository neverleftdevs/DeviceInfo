package com.example.data.apps

import com.example.model.DecompiledClassSource
import com.example.model.DecompiledDexClassSummary
import com.example.model.DecompiledDexField
import com.example.model.DecompiledDexMethod
import com.example.model.DexSummaryInfo
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Fast, direct ByteBuffer-backed DEX parser and on-demand Dalvik/Java-pseudocode decompiler.
 * Indexes class definitions in milliseconds with lazy string resolution, then disassembles
 * any selected class on demand.
 */
class ParsedDexArchive(
    val fileName: String,
    private val bytes: ByteArray
) {
    private val buf: ByteBuffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

    val dexVersion: String
    val stringCount: Int
    val stringIdsOff: Int
    val typeCount: Int
    val typeIdsOff: Int
    val protoCount: Int
    val protoIdsOff: Int
    val fieldCount: Int
    val fieldIdsOff: Int
    val methodCount: Int
    val methodIdsOff: Int
    val classDefCount: Int
    val classDefsOff: Int

    private val stringCache: Array<String?>
    private val typeDescriptorIdx: IntArray

    init {
        require(bytes.size >= 112) { "Invalid DEX file ($fileName): header too short." }
        val magicBytes = bytes.copyOfRange(0, 8)
        val magicStr = String(magicBytes, Charsets.US_ASCII)
        require(magicStr.startsWith("dex\n")) { "Invalid DEX magic in $fileName" }
        dexVersion = magicStr.substring(4, 7)

        val endianTag = buf.getInt(40)
        require(endianTag == 0x12345678) { "Unsupported DEX endianness in $fileName" }

        stringIdsOff = buf.getInt(60)
        stringCount = boundedTableCount(buf.getInt(56), stringIdsOff, 4)
        typeIdsOff = buf.getInt(68)
        typeCount = boundedTableCount(buf.getInt(64), typeIdsOff, 4)
        protoIdsOff = buf.getInt(76)
        protoCount = boundedTableCount(buf.getInt(72), protoIdsOff, 12)
        fieldIdsOff = buf.getInt(84)
        fieldCount = boundedTableCount(buf.getInt(80), fieldIdsOff, 8)
        methodIdsOff = buf.getInt(92)
        methodCount = boundedTableCount(buf.getInt(88), methodIdsOff, 8)
        classDefsOff = buf.getInt(100)
        classDefCount = boundedTableCount(buf.getInt(96), classDefsOff, 32)

        stringCache = arrayOfNulls(stringCount)
        typeDescriptorIdx = IntArray(typeCount) { idx ->
            val offLong = typeIdsOff.toLong() + idx.toLong() * 4L
            if (offLong >= 0L && offLong + 4L <= bytes.size.toLong()) buf.getInt(offLong.toInt()) else -1
        }
    }

    private fun boundedTableCount(rawCount: Int, tableOffset: Int, entrySizeBytes: Int): Int {
        if (rawCount <= 0 || tableOffset < 0 || tableOffset >= bytes.size) return 0
        val maxEntries = ((bytes.size - tableOffset).toLong() / entrySizeBytes.toLong())
            .coerceIn(0L, Int.MAX_VALUE.toLong())
            .toInt()
        return minOf(rawCount, maxEntries)
    }

    fun summaryInfo(): DexSummaryInfo = DexSummaryInfo(
        fileName = fileName,
        dexVersion = dexVersion,
        fileSizeBytes = bytes.size,
        stringCount = stringCount,
        typeCount = typeCount,
        protoCount = protoCount,
        fieldCount = fieldCount,
        methodCount = methodCount,
        classDefCount = classDefCount
    )

    fun readAllClassSummaries(): List<DecompiledDexClassSummary> {
        if (classDefCount == 0) return emptyList()
        val out = ArrayList<DecompiledDexClassSummary>(classDefCount)
        for (i in 0 until classDefCount) {
            val offLong = classDefsOff.toLong() + i.toLong() * 32L
            if (offLong < 0L || offLong + 32L > bytes.size.toLong()) break
            val off = offLong.toInt()
            val classIdx = buf.getInt(off)
            val accessFlags = buf.getInt(off + 4)
            val superclassIdx = buf.getInt(off + 8)
            val interfacesOff = buf.getInt(off + 12)
            val sourceFileIdx = buf.getInt(off + 16)
            /* annotationsOff = buf.getInt(off + 20) */
            val classDataOff = buf.getInt(off + 24)

            val descriptor = getTypeDescriptor(classIdx)
            val fqcn = descriptorToJavaType(descriptor)
            val lastDot = fqcn.lastIndexOf('.')
            val pkg = if (lastDot > 0) fqcn.substring(0, lastDot) else "(default)"
            val simple = if (lastDot > 0) fqcn.substring(lastDot + 1) else fqcn
            val superName = if (superclassIdx != -1) descriptorToJavaType(getTypeDescriptor(superclassIdx)) else null
            val sourceFile = if (sourceFileIdx != -1) getString(sourceFileIdx) else null
            val interfaces = readTypeList(interfacesOff).map { descriptorToJavaType(it) }

            out.add(
                DecompiledDexClassSummary(
                    dexFileName = fileName,
                    descriptor = descriptor,
                    className = fqcn,
                    packageName = pkg,
                    simpleName = simple,
                    superclassName = superName,
                    interfaces = interfaces,
                    accessFlags = accessFlags,
                    sourceFile = sourceFile,
                    classDataOffset = classDataOff
                )
            )
        }
        return out
    }

    fun readSampleStrings(maxCount: Int = 400): List<String> {
        val out = ArrayList<String>(minOf(maxCount, stringCount))
        for (i in 0 until stringCount) {
            val s = readStringUncached(i)
            if (s.length in 3..240 && !s.startsWith("L") && !s.startsWith("[")) {
                out.add(s)
                if (out.size >= maxCount) break
            }
        }
        return out
    }

    fun searchStrings(query: String, limit: Int = 250): List<String> {
        if (query.isBlank()) return readSampleStrings(limit)
        val out = ArrayList<String>(minOf(limit, 128))
        for (i in 0 until stringCount) {
            val s = readStringUncached(i)
            if (s.contains(query, ignoreCase = true)) {
                out.add(s)
                if (out.size >= limit) break
            }
        }
        return out
    }

    fun decompileClass(summary: DecompiledDexClassSummary): DecompiledClassSource {
        val fields = mutableListOf<DecompiledDexField>()
        val methods = mutableListOf<DecompiledDexMethod>()

        if (summary.classDataOffset > 0 && summary.classDataOffset < bytes.size) {
            var pos = summary.classDataOffset
            val staticFieldsSize = readUleb128(pos).also { pos = it.second }.first
            val instanceFieldsSize = readUleb128(pos).also { pos = it.second }.first
            val directMethodsSize = readUleb128(pos).also { pos = it.second }.first
            val virtualMethodsSize = readUleb128(pos).also { pos = it.second }.first

            var fieldIdxAcc = 0
            for (i in 0 until staticFieldsSize) {
                if (pos >= bytes.size) break
                val diff = readUleb128(pos).also { pos = it.second }.first
                if (pos >= bytes.size) break
                val flags = readUleb128(pos).also { pos = it.second }.first
                fieldIdxAcc += diff
                fields.add(resolveField(fieldIdxAcc, flags, isStatic = true))
            }

            fieldIdxAcc = 0
            for (i in 0 until instanceFieldsSize) {
                if (pos >= bytes.size) break
                val diff = readUleb128(pos).also { pos = it.second }.first
                if (pos >= bytes.size) break
                val flags = readUleb128(pos).also { pos = it.second }.first
                fieldIdxAcc += diff
                fields.add(resolveField(fieldIdxAcc, flags, isStatic = false))
            }

            var methodIdxAcc = 0
            for (i in 0 until directMethodsSize) {
                if (pos >= bytes.size) break
                val diff = readUleb128(pos).also { pos = it.second }.first
                if (pos >= bytes.size) break
                val flags = readUleb128(pos).also { pos = it.second }.first
                if (pos >= bytes.size) break
                val codeOff = readUleb128(pos).also { pos = it.second }.first
                methodIdxAcc += diff
                methods.add(resolveMethod(methodIdxAcc, flags, codeOff))
            }

            methodIdxAcc = 0
            for (i in 0 until virtualMethodsSize) {
                if (pos >= bytes.size) break
                val diff = readUleb128(pos).also { pos = it.second }.first
                if (pos >= bytes.size) break
                val flags = readUleb128(pos).also { pos = it.second }.first
                if (pos >= bytes.size) break
                val codeOff = readUleb128(pos).also { pos = it.second }.first
                methodIdxAcc += diff
                methods.add(resolveMethod(methodIdxAcc, flags, codeOff))
            }
        }

        val javaCode = renderJavaPseudocode(summary, fields, methods)
        val smaliCode = renderSmaliCode(summary, fields, methods)
        return DecompiledClassSource(
            summary = summary,
            javaPseudocode = javaCode,
            smaliCode = smaliCode,
            fields = fields,
            methods = methods
        )
    }

    private fun resolveField(fieldIdx: Int, flags: Int, isStatic: Boolean): DecompiledDexField {
        val offLong = fieldIdsOff.toLong() + fieldIdx.toLong() * 8L
        if (fieldIdx !in 0 until fieldCount || offLong < 0L || offLong + 8L > bytes.size.toLong()) {
            return DecompiledDexField("field_$fieldIdx", "Object", formatAccessFlags(flags, isMethod = false), isStatic)
        }
        val off = offLong.toInt()
        /* val classIdx = buf.getShort(off).toInt() and 0xFFFF */
        val typeIdx = buf.getShort(off + 2).toInt() and 0xFFFF
        val nameIdx = buf.getInt(off + 4)
        return DecompiledDexField(
            name = getString(nameIdx),
            typeName = descriptorToJavaType(getTypeDescriptor(typeIdx)),
            modifiers = formatAccessFlags(flags, isMethod = false),
            isStatic = isStatic
        )
    }

    private fun resolveMethod(methodIdx: Int, flags: Int, codeOff: Int): DecompiledDexMethod {
        val offLong = methodIdsOff.toLong() + methodIdx.toLong() * 8L
        if (methodIdx !in 0 until methodCount || offLong < 0L || offLong + 8L > bytes.size.toLong()) {
            return DecompiledDexMethod("method_$methodIdx", "void", emptyList(), formatAccessFlags(flags, isMethod = true), 0, 0, 0, emptyList(), emptyList())
        }
        val off = offLong.toInt()
        val protoIdx = buf.getShort(off + 2).toInt() and 0xFFFF
        val nameIdx = buf.getInt(off + 4)
        val methodName = getString(nameIdx)
        val (returnType, paramTypes) = readProto(protoIdx)

        var registersCount = 0
        var insCount = 0
        var insnsCount = 0
        val smaliLines = mutableListOf<String>()
        val pseudoLines = mutableListOf<String>()

        if (codeOff > 0 && codeOff.toLong() + 16L <= bytes.size.toLong()) {
            registersCount = buf.getShort(codeOff).toInt() and 0xFFFF
            insCount = buf.getShort(codeOff + 2).toInt() and 0xFFFF
            insnsCount = buf.getInt(codeOff + 12).coerceAtLeast(0)
            val insnsByteOff = codeOff + 16
            if (insnsCount > 0 && insnsByteOff.toLong() + insnsCount.toLong() * 2L <= bytes.size.toLong()) {
                disassembleMethodBytecode(
                    insnsByteOff = insnsByteOff,
                    insnsSizeUnits = insnsCount,
                    smaliOut = smaliLines,
                    pseudoOut = pseudoLines
                )
            }
        }

        return DecompiledDexMethod(
            name = methodName,
            returnType = returnType,
            parameterTypes = paramTypes,
            modifiers = formatAccessFlags(flags, isMethod = true),
            registersCount = registersCount,
            insCount = insCount,
            instructionCount = insnsCount,
            smaliInstructions = smaliLines,
            pseudoStatements = pseudoLines
        )
    }

    private fun disassembleMethodBytecode(
        insnsByteOff: Int,
        insnsSizeUnits: Int,
        smaliOut: MutableList<String>,
        pseudoOut: MutableList<String>
    ) {
        var pc = 0
        val maxLines = 180
        while (pc < insnsSizeUnits && smaliOut.size < maxLines) {
            val unit = buf.getShort(insnsByteOff + pc * 2).toInt() and 0xFFFF
            val op = unit and 0xFF
            val hi = (unit ushr 8) and 0xFF

            val addr = String.format("%04x", pc)
            var step = 1

            when (op) {
                0x00 -> {
                    // nop or payload (packed-switch / sparse-switch / fill-array-data)
                    if (unit == 0x0100 && pc + 2 < insnsSizeUnits) {
                        val size = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        smaliOut.add("$addr: .packed-switch ($size entries)")
                        val rawStep = 4L + size.toLong() * 2L
                        step = rawStep.coerceIn(1L, (insnsSizeUnits - pc).toLong().coerceAtLeast(1L)).toInt()
                    } else if (unit == 0x0200 && pc + 1 < insnsSizeUnits) {
                        val size = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        smaliOut.add("$addr: .sparse-switch ($size entries)")
                        val rawStep = 2L + size.toLong() * 4L
                        step = rawStep.coerceIn(1L, (insnsSizeUnits - pc).toLong().coerceAtLeast(1L)).toInt()
                    } else if (unit == 0x0300 && pc + 3 < insnsSizeUnits) {
                        val elemW = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val count = buf.getInt(insnsByteOff + (pc + 2) * 2)
                        smaliOut.add("$addr: .array-data ($count x ${elemW}B)")
                        step = if (count <= 0 || elemW <= 0) {
                            4.coerceAtMost((insnsSizeUnits - pc).coerceAtLeast(1))
                        } else {
                            val rawStep = 4L + (count.toLong() * elemW.toLong() + 1L) / 2L
                            rawStep.coerceIn(1L, (insnsSizeUnits - pc).toLong().coerceAtLeast(1L)).toInt()
                        }
                    } else {
                        smaliOut.add("$addr: nop")
                    }
                }
                0x01, 0x04, 0x07 -> {
                    val vA = hi and 0x0F
                    val vB = (hi ushr 4) and 0x0F
                    val name = when (op) { 0x01 -> "move"; 0x04 -> "move-wide"; else -> "move-object" }
                    smaliOut.add("$addr: $name v$vA, v$vB")
                }
                0x0a, 0x0b, 0x0c, 0x0d -> {
                    val name = when (op) {
                        0x0a -> "move-result"
                        0x0b -> "move-result-wide"
                        0x0c -> "move-result-object"
                        else -> "move-exception"
                    }
                    smaliOut.add("$addr: $name v$hi")
                    if (op == 0x0d) pseudoOut.add("catch (Exception e /* v$hi */)")
                }
                0x0e -> {
                    smaliOut.add("$addr: return-void")
                    pseudoOut.add("return;")
                }
                0x0f, 0x10, 0x11 -> {
                    val name = when (op) { 0x0f -> "return"; 0x10 -> "return-wide"; else -> "return-object" }
                    smaliOut.add("$addr: $name v$hi")
                    pseudoOut.add("return v$hi;")
                }
                0x12 -> {
                    val vA = hi and 0x0F
                    val lit = ((hi ushr 4) shl 28) shr 28
                    smaliOut.add("$addr: const/4 v$vA, #$lit")
                    pseudoOut.add("v$vA = $lit;")
                }
                0x13, 0x15, 0x16, 0x19 -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val s16 = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt()
                        val name = when (op) {
                            0x13 -> "const/16"
                            0x15 -> "const/high16"
                            0x16 -> "const-wide/16"
                            else -> "const-wide/high16"
                        }
                        smaliOut.add("$addr: $name v$hi, #$s16")
                        pseudoOut.add("v$hi = $s16;")
                        step = 2
                    }
                }
                0x14, 0x17 -> {
                    if (pc + 2 < insnsSizeUnits) {
                        val i32 = buf.getInt(insnsByteOff + (pc + 1) * 2)
                        val name = if (op == 0x14) "const" else "const-wide/32"
                        smaliOut.add("$addr: $name v$hi, #$i32")
                        pseudoOut.add("v$hi = $i32;")
                        step = 3
                    }
                }
                0x1a -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val strIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val strVal = escapeInline(getString(strIdx))
                        smaliOut.add("$addr: const-string v$hi, \"$strVal\"")
                        pseudoOut.add("v$hi = \"$strVal\";")
                        step = 2
                    }
                }
                0x1b -> {
                    if (pc + 2 < insnsSizeUnits) {
                        val strIdx = buf.getInt(insnsByteOff + (pc + 1) * 2)
                        val strVal = escapeInline(getString(strIdx))
                        smaliOut.add("$addr: const-string/jumbo v$hi, \"$strVal\"")
                        pseudoOut.add("v$hi = \"$strVal\";")
                        step = 3
                    }
                }
                0x1c, 0x1f, 0x22 -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val typeIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val typeName = descriptorToJavaType(getTypeDescriptor(typeIdx))
                        val opName = when (op) {
                            0x1c -> "const-class"
                            0x1f -> "check-cast"
                            else -> "new-instance"
                        }
                        smaliOut.add("$addr: $opName v$hi, $typeName")
                        when (op) {
                            0x22 -> pseudoOut.add("v$hi = new $typeName();")
                            0x1f -> pseudoOut.add("v$hi = ($typeName) v$hi;")
                            else -> pseudoOut.add("v$hi = $typeName.class;")
                        }
                        step = 2
                    }
                }
                0x20, 0x23 -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val vA = hi and 0x0F
                        val vB = (hi ushr 4) and 0x0F
                        val typeIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val typeName = descriptorToJavaType(getTypeDescriptor(typeIdx))
                        val opName = if (op == 0x20) "instance-of" else "new-array"
                        smaliOut.add("$addr: $opName v$vA, v$vB, $typeName")
                        pseudoOut.add(if (op == 0x20) "v$vA = v$vB instanceof $typeName;" else "v$vA = new $typeName[v$vB];")
                        step = 2
                    }
                }
                0x27 -> {
                    smaliOut.add("$addr: throw v$hi")
                    pseudoOut.add("throw v$hi;")
                }
                0x28 -> {
                    val off8 = hi.toByte().toInt()
                    smaliOut.add("$addr: goto ${String.format("%04x", pc + off8)}")
                }
                0x29 -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val off16 = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt()
                        smaliOut.add("$addr: goto/16 ${String.format("%04x", pc + off16)}")
                        step = 2
                    }
                }
                in 0x32..0x37 -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val vA = hi and 0x0F
                        val vB = (hi ushr 4) and 0x0F
                        val off16 = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt()
                        val cond = when (op) {
                            0x32 -> "if-eq"
                            0x33 -> "if-ne"
                            0x34 -> "if-lt"
                            0x35 -> "if-ge"
                            0x36 -> "if-gt"
                            else -> "if-le"
                        }
                        smaliOut.add("$addr: $cond v$vA, v$vB, :${String.format("%04x", pc + off16)}")
                        step = 2
                    }
                }
                in 0x38..0x3d -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val off16 = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt()
                        val cond = when (op) {
                            0x38 -> "if-eqz"
                            0x39 -> "if-nez"
                            0x3a -> "if-ltz"
                            0x3b -> "if-gez"
                            0x3c -> "if-gtz"
                            else -> "if-lez"
                        }
                        smaliOut.add("$addr: $cond v$hi, :${String.format("%04x", pc + off16)}")
                        step = 2
                    }
                }
                in 0x52..0x5f -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val vA = hi and 0x0F
                        val vB = (hi ushr 4) and 0x0F
                        val fIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val fRef = formatFieldRef(fIdx)
                        val opName = if (op <= 0x58) "iget" else "iput"
                        smaliOut.add("$addr: $opName v$vA, v$vB, $fRef")
                        if (op <= 0x58) {
                            pseudoOut.add("v$vA = v$vB.${fRef.substringAfterLast('.')};")
                        } else {
                            pseudoOut.add("v$vB.${fRef.substringAfterLast('.')} = v$vA;")
                        }
                        step = 2
                    }
                }
                in 0x60..0x6d -> {
                    if (pc + 1 < insnsSizeUnits) {
                        val fIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val fRef = formatFieldRef(fIdx)
                        val isGet = op <= 0x66
                        val opName = if (isGet) "sget" else "sput"
                        smaliOut.add("$addr: $opName v$hi, $fRef")
                        if (isGet) pseudoOut.add("v$hi = $fRef;") else pseudoOut.add("$fRef = v$hi;")
                        step = 2
                    }
                }
                in 0x6e..0x72 -> {
                    if (pc + 2 < insnsSizeUnits) {
                        val argCount = (hi ushr 4) and 0x0F
                        val methodIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val argWord = buf.getShort(insnsByteOff + (pc + 2) * 2).toInt() and 0xFFFF
                        val args = buildInvokeArgs(argCount, hi and 0x0F, argWord)
                        val mRef = formatMethodRef(methodIdx)
                        val opName = when (op) {
                            0x6e -> "invoke-virtual"
                            0x6f -> "invoke-super"
                            0x70 -> "invoke-direct"
                            0x71 -> "invoke-static"
                            else -> "invoke-interface"
                        }
                        smaliOut.add("$addr: $opName {${args.joinToString(", ")}}, $mRef")
                        val callExpr = if (op == 0x71) {
                            "$mRef(${args.joinToString(", ")});"
                        } else {
                            val recv = args.firstOrNull() ?: "this"
                            val rest = if (args.size > 1) args.drop(1).joinToString(", ") else ""
                            "$recv.${mRef.substringAfterLast('.')}($rest);"
                        }
                        pseudoOut.add(callExpr)
                        step = 3
                    }
                }
                in 0x74..0x78 -> {
                    if (pc + 2 < insnsSizeUnits) {
                        val argCount = hi
                        val methodIdx = buf.getShort(insnsByteOff + (pc + 1) * 2).toInt() and 0xFFFF
                        val firstReg = buf.getShort(insnsByteOff + (pc + 2) * 2).toInt() and 0xFFFF
                        val mRef = formatMethodRef(methodIdx)
                        val opName = when (op) {
                            0x74 -> "invoke-virtual/range"
                            0x75 -> "invoke-super/range"
                            0x76 -> "invoke-direct/range"
                            0x77 -> "invoke-static/range"
                            else -> "invoke-interface/range"
                        }
                        val rangeStr = if (argCount > 0) "v$firstReg .. v${firstReg + argCount - 1}" else ""
                        smaliOut.add("$addr: $opName {$rangeStr}, $mRef")
                        pseudoOut.add("$mRef($rangeStr);")
                        step = 3
                    }
                }
                else -> {
                    val width = opcodeInstructionWidth(op)
                    smaliOut.add("$addr: op_0x${op.toString(16).padStart(2, '0')} (width=$width)")
                    step = width.coerceAtLeast(1)
                }
            }
            pc += step.coerceAtLeast(1)
        }
        if (pc < insnsSizeUnits) {
            smaliOut.add("... (${insnsSizeUnits - pc} more code units)")
        }
    }

    private fun buildInvokeArgs(argCount: Int, gReg: Int, argWord: Int): List<String> {
        val list = ArrayList<String>(argCount.coerceAtMost(5))
        val regs = intArrayOf(
            argWord and 0x0F,
            (argWord ushr 4) and 0x0F,
            (argWord ushr 8) and 0x0F,
            (argWord ushr 12) and 0x0F,
            gReg
        )
        for (i in 0 until argCount.coerceAtMost(5)) {
            list.add("v${regs[i]}")
        }
        return list
    }

    private fun opcodeInstructionWidth(op: Int): Int = when (op) {
        in 0x00..0x01, in 0x04..0x07, in 0x0a..0x12, 0x21, 0x27, 0x28, in 0x7b..0x8f, in 0xb0..0xcf -> 1
        in 0x02..0x03, in 0x08..0x09, 0x13, 0x15, 0x16, 0x19, 0x1a, in 0x1c..0x20, in 0x22..0x23, 0x29,
        in 0x2d..0x3d, in 0x44..0x6d, in 0x90..0xaf, in 0xd0..0xe2 -> 2
        0x14, 0x17, 0x1b, in 0x24..0x26, in 0x2a..0x2c, in 0x6e..0x72, in 0x74..0x78 -> 3
        0x18 -> 5
        else -> 1
    }

    private fun formatFieldRef(fieldIdx: Int): String {
        val offLong = fieldIdsOff.toLong() + fieldIdx.toLong() * 8L
        if (fieldIdx !in 0 until fieldCount || offLong < 0L || offLong + 8L > bytes.size.toLong()) return "field#$fieldIdx"
        val off = offLong.toInt()
        val classIdx = buf.getShort(off).toInt() and 0xFFFF
        val nameIdx = buf.getInt(off + 4)
        val cls = descriptorToJavaType(getTypeDescriptor(classIdx)).substringAfterLast('.')
        return "$cls.${getString(nameIdx)}"
    }

    private fun formatMethodRef(methodIdx: Int): String {
        val offLong = methodIdsOff.toLong() + methodIdx.toLong() * 8L
        if (methodIdx !in 0 until methodCount || offLong < 0L || offLong + 8L > bytes.size.toLong()) return "method#$methodIdx"
        val off = offLong.toInt()
        val classIdx = buf.getShort(off).toInt() and 0xFFFF
        val nameIdx = buf.getInt(off + 4)
        val cls = descriptorToJavaType(getTypeDescriptor(classIdx)).substringAfterLast('.')
        return "$cls.${getString(nameIdx)}"
    }

    private fun renderJavaPseudocode(
        summary: DecompiledDexClassSummary,
        fields: List<DecompiledDexField>,
        methods: List<DecompiledDexMethod>
    ): String = buildString {
        if (summary.packageName != "(default)") {
            append("package ").append(summary.packageName).append(";\n\n")
        }
        summary.sourceFile?.let {
            append("// Source: ").append(it).append('\n')
        }
        append("// DEX: ").append(summary.dexFileName).append('\n')
        val mods = formatAccessFlags(summary.accessFlags, isMethod = false)
        val kind = when {
            (summary.accessFlags and 0x0200) != 0 -> "interface"
            (summary.accessFlags and 0x4000) != 0 -> "enum"
            else -> "class"
        }
        if (mods.isNotEmpty()) append(mods).append(' ')
        append(kind).append(' ').append(summary.simpleName)
        if (!summary.superclassName.isNullOrBlank() && summary.superclassName != "java.lang.Object") {
            append(" extends ").append(summary.superclassName.substringAfterLast('.'))
        }
        if (summary.interfaces.isNotEmpty()) {
            append(" implements ").append(summary.interfaces.joinToString(", ") { it.substringAfterLast('.') })
        }
        append(" {\n\n")

        if (fields.isNotEmpty()) {
            fields.forEach { f ->
                append("    ")
                if (f.modifiers.isNotEmpty()) append(f.modifiers).append(' ')
                append(f.typeName.substringAfterLast('.')).append(' ').append(f.name).append(";\n")
            }
            append('\n')
        }

        methods.forEach { m ->
            append("    ")
            if (m.modifiers.isNotEmpty()) append(m.modifiers).append(' ')
            val params = m.parameterTypes.mapIndexed { idx, t -> "${t.substringAfterLast('.')} p$idx" }.joinToString(", ")
            if (m.name == "<init>" || m.name == "<clinit>") {
                append(if (m.name == "<clinit>") "static" else summary.simpleName)
                if (m.name == "<init>") append('(').append(params).append(')')
            } else {
                append(m.returnType.substringAfterLast('.')).append(' ').append(m.name).append('(').append(params).append(')')
            }
            if (m.instructionCount == 0) {
                append(";\n\n")
            } else {
                append(" {\n")
                if (m.pseudoStatements.isEmpty()) {
                    append("        // ${m.instructionCount} Dalvik code units (${m.registersCount} registers)\n")
                } else {
                    m.pseudoStatements.take(60).forEach { stmt ->
                        append("        ").append(stmt).append('\n')
                    }
                    if (m.pseudoStatements.size > 60) {
                        append("        // ... (${m.pseudoStatements.size - 60} more statements)\n")
                    }
                }
                append("    }\n\n")
            }
        }
        append("}\n")
    }

    private fun renderSmaliCode(
        summary: DecompiledDexClassSummary,
        fields: List<DecompiledDexField>,
        methods: List<DecompiledDexMethod>
    ): String = buildString {
        append(".class ").append(formatAccessFlags(summary.accessFlags, isMethod = false)).append(' ').append(summary.descriptor).append('\n')
        summary.superclassName?.let { append(".super ").append(javaTypeToDescriptor(it)).append('\n') }
        summary.sourceFile?.let { append(".source \"").append(it).append("\"\n") }
        summary.interfaces.forEach { iface ->
            append(".implements ").append(javaTypeToDescriptor(iface)).append('\n')
        }
        append('\n')
        fields.forEach { f ->
            append(".field ").append(f.modifiers).append(' ').append(f.name).append(':').append(javaTypeToDescriptor(f.typeName)).append('\n')
        }
        if (fields.isNotEmpty()) append('\n')
        methods.forEach { m ->
            val paramDesc = m.parameterTypes.joinToString("") { javaTypeToDescriptor(it) }
            val retDesc = javaTypeToDescriptor(m.returnType)
            append(".method ").append(m.modifiers).append(' ').append(m.name).append('(').append(paramDesc).append(')').append(retDesc).append('\n')
            if (m.instructionCount > 0) {
                append("    .registers ").append(m.registersCount).append('\n')
                m.smaliInstructions.forEach { line ->
                    append("    ").append(line).append('\n')
                }
            }
            append(".end method\n\n")
        }
    }

    private fun readProto(protoIdx: Int): Pair<String, List<String>> {
        val offLong = protoIdsOff.toLong() + protoIdx.toLong() * 12L
        if (protoIdx !in 0 until protoCount || offLong < 0L || offLong + 12L > bytes.size.toLong()) return "void" to emptyList()
        val off = offLong.toInt()
        val returnTypeIdx = buf.getInt(off + 4)
        val paramsOff = buf.getInt(off + 8)
        val retType = descriptorToJavaType(getTypeDescriptor(returnTypeIdx))
        val params = readTypeList(paramsOff).map { descriptorToJavaType(it) }
        return retType to params
    }

    private fun readTypeList(offset: Int): List<String> {
        if (offset <= 0 || offset.toLong() + 4L > bytes.size.toLong()) return emptyList()
        val count = buf.getInt(offset).coerceIn(0, 256)
        val out = ArrayList<String>(count)
        for (i in 0 until count) {
            val posLong = offset.toLong() + 4L + i.toLong() * 2L
            if (posLong + 2L > bytes.size.toLong()) break
            val typeIdx = buf.getShort(posLong.toInt()).toInt() and 0xFFFF
            out.add(getTypeDescriptor(typeIdx))
        }
        return out
    }

    private fun getTypeDescriptor(typeIdx: Int): String {
        if (typeIdx !in 0 until typeCount) return "Ljava/lang/Object;"
        val strIdx = typeDescriptorIdx[typeIdx]
        return getString(strIdx)
    }

    private fun readStringUncached(strIdx: Int): String {
        if (strIdx !in 0 until stringCount) return ""
        stringCache[strIdx]?.let { return it }
        val idOffLong = stringIdsOff.toLong() + strIdx.toLong() * 4L
        if (idOffLong < 0L || idOffLong + 4L > bytes.size.toLong()) return ""
        val dataOff = buf.getInt(idOffLong.toInt())
        if (dataOff <= 0 || dataOff >= bytes.size) return ""
        return decodeMutf8At(dataOff)
    }

    fun getString(strIdx: Int): String {
        if (strIdx !in 0 until stringCount) return ""
        stringCache[strIdx]?.let { return it }
        val idOffLong = stringIdsOff.toLong() + strIdx.toLong() * 4L
        if (idOffLong < 0L || idOffLong + 4L > bytes.size.toLong()) return ""
        val dataOff = buf.getInt(idOffLong.toInt())
        if (dataOff <= 0 || dataOff >= bytes.size) return ""
        val decoded = decodeMutf8At(dataOff)
        stringCache[strIdx] = decoded
        return decoded
    }

    private fun decodeMutf8At(startOff: Int): String {
        var pos = startOff
        // Skip ULEB128 UTF-16 char count
        val (_, nextPos) = readUleb128(pos)
        pos = nextPos
        val chars = StringBuilder()
        while (pos < bytes.size) {
            val a = bytes[pos++].toInt() and 0xFF
            if (a == 0) break
            when {
                a < 0x80 -> chars.append(a.toChar())
                (a and 0xE0) == 0xC0 && pos < bytes.size -> {
                    val b = bytes[pos++].toInt() and 0xFF
                    chars.append((((a and 0x1F) shl 6) or (b and 0x3F)).toChar())
                }
                (a and 0xF0) == 0xE0 && pos + 1 < bytes.size -> {
                    val b = bytes[pos++].toInt() and 0xFF
                    val c = bytes[pos++].toInt() and 0xFF
                    chars.append((((a and 0x0F) shl 12) or ((b and 0x3F) shl 6) or (c and 0x3F)).toChar())
                }
                else -> chars.append('?')
            }
        }
        return chars.toString()
    }

    private fun readUleb128(startPos: Int): Pair<Int, Int> {
        var pos = startPos
        var result = 0
        var shift = 0
        while (pos < bytes.size) {
            val b = bytes[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F) shl shift)
            if ((b and 0x80) == 0) break
            shift += 7
            if (shift > 28) break
        }
        return result to pos
    }

    companion object {
        fun descriptorToJavaType(desc: String): String {
            if (desc.isEmpty()) return "void"
            var arrDim = 0
            var i = 0
            while (i < desc.length && desc[i] == '[') {
                arrDim++
                i++
            }
            val base = if (i >= desc.length) {
                "Object"
            } else {
                when (desc[i]) {
                    'V' -> "void"
                    'Z' -> "boolean"
                    'B' -> "byte"
                    'S' -> "short"
                    'C' -> "char"
                    'I' -> "int"
                    'J' -> "long"
                    'F' -> "float"
                    'D' -> "double"
                    'L' -> desc.substring(i + 1).removeSuffix(";").replace('/', '.')
                    else -> desc.substring(i)
                }
            }
            return if (arrDim == 0) base else base + "[]".repeat(arrDim)
        }

        private fun javaTypeToDescriptor(javaType: String): String {
            var type = javaType
            val dims = StringBuilder()
            while (type.endsWith("[]")) {
                dims.append('[')
                type = type.dropLast(2)
            }
            val base = when (type) {
                "void" -> "V"
                "boolean" -> "Z"
                "byte" -> "B"
                "short" -> "S"
                "char" -> "C"
                "int" -> "I"
                "long" -> "J"
                "float" -> "F"
                "double" -> "D"
                else -> "L${type.replace('.', '/')};"
            }
            return dims.toString() + base
        }

        fun formatAccessFlags(flags: Int, isMethod: Boolean): String {
            val parts = mutableListOf<String>()
            if ((flags and 0x0001) != 0) parts.add("public")
            if ((flags and 0x0002) != 0) parts.add("private")
            if ((flags and 0x0004) != 0) parts.add("protected")
            if ((flags and 0x0008) != 0) parts.add("static")
            if ((flags and 0x0010) != 0) parts.add("final")
            if ((flags and 0x0020) != 0 && isMethod) parts.add("synchronized")
            if ((flags and 0x0400) != 0) parts.add("abstract")
            if ((flags and 0x0100) != 0 && isMethod) parts.add("native")
            return parts.joinToString(" ")
        }

        private fun escapeInline(s: String): String {
            val clipped = if (s.length > 96) s.take(96) + "…" else s
            return clipped.replace("\n", "\\n").replace("\r", "\\r").replace("\"", "\\\"")
        }
    }
}

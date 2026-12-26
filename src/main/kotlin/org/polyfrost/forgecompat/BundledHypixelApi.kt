package org.polyfrost.forgecompat

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.commons.ClassRemapper
import org.objectweb.asm.commons.Remapper

internal object BundledHypixelApi {
    private const val PACKAGE = "net/hypixel/"
    private const val API = "net/hypixel/modapi/"
    private const val SENDER = "setPacketSender"

    fun relocate(entries: MutableMap<String, ByteArray>, jarName: String) {
        if ("${API}HypixelModAPI.class" !in entries || entries.none { (name, bytes) -> setsSender(name, bytes) }) return
        val classes = entries.keys.filterTo(HashSet()) { it.startsWith(PACKAGE) && it.endsWith(".class") }
        val prefix = "forgecompat/bundled/${Integer.toHexString(jarName.hashCode())}/"
        val remapper = object : Remapper(Opcodes.ASM9) {
            override fun map(internalName: String): String = if ("$internalName.class" in classes) prefix + internalName else internalName
        }
        val relocated = LinkedHashMap<String, ByteArray>()
        for ((name, bytes) in entries) {
            if (!name.endsWith(".class")) {
                relocated[name] = bytes
                continue
            }
            val writer = ClassWriter(0)
            ClassReader(bytes).accept(ClassRemapper(writer, remapper), 0)
            relocated[if (name in classes) prefix + name else name] = writer.toByteArray()
        }
        entries.clear()
        entries.putAll(relocated)
    }

    private fun setsSender(name: String, bytes: ByteArray): Boolean =
        name.endsWith(".class") && !name.startsWith(API) && String(bytes, Charsets.ISO_8859_1).contains(SENDER)
}

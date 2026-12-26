package org.polyfrost.forgecompat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes

class BundledHypixelApiTest {
    @Test
    fun `mods that set the packet sender get a private copy`() {
        val entries = jar("setPacketSender")
        BundledHypixelApi.relocate(entries, "mod.jar")
        val api = entries.keys.single { it.endsWith("HypixelModAPI.class") }
        assertTrue(api != "$API.class")
        assertEquals(api.removeSuffix(".class"), ClassReader(entries.getValue(api)).className)
        assertTrue(String(entries.getValue("Mod.class"), Charsets.ISO_8859_1).contains(api.removeSuffix(".class")))
    }

    @Test
    fun `mods that leave the packet sender alone keep sharing the API`() {
        val entries = jar("subscribeToEventPacket")
        BundledHypixelApi.relocate(entries, "mod.jar")
        assertEquals(setOf("$API.class", "Mod.class"), entries.keys)
    }

    @Test
    fun `mods that bundle an API without a packet sender keep sharing it`() {
        val entries = jar("setPacketSender", apiMethod = "sendPacket")
        BundledHypixelApi.relocate(entries, "mod.jar")
        assertEquals(setOf("$API.class", "Mod.class"), entries.keys)
    }

    private fun jar(call: String, apiMethod: String = "setPacketSender"): MutableMap<String, ByteArray> {
        val mod = ClassWriter(0)
        mod.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "Mod", null, "java/lang/Object", null)
        with(mod.visitMethod(Opcodes.ACC_STATIC, "init", "()V", null, null)) {
            visitCode()
            visitInsn(Opcodes.ACONST_NULL)
            visitMethodInsn(Opcodes.INVOKEVIRTUAL, API, call, "()V", false)
            visitInsn(Opcodes.RETURN)
            visitMaxs(1, 0)
            visitEnd()
        }
        val api = ClassWriter(0)
        api.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, API, null, "java/lang/Object", null)
        api.visitMethod(Opcodes.ACC_PUBLIC or Opcodes.ACC_ABSTRACT, apiMethod, "()V", null, null).visitEnd()
        return linkedMapOf("$API.class" to api.toByteArray(), "Mod.class" to mod.toByteArray())
    }

    private companion object {
        const val API = "net/hypixel/modapi/HypixelModAPI"
    }
}

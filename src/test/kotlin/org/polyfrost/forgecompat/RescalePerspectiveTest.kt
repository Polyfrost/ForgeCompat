package org.polyfrost.forgecompat

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

class RescalePerspectiveTest {
    @Test
    fun `mixin sees the original call and the hook comes back afterwards`() {
        val hooked = RescalePerspective.hookedMethods(classWith(PROJECT, "render"), classWith(HOOKS, "render"))
        assertEquals(setOf("render(IFJ)V"), hooked)

        val seenByMixin = RescalePerspective.unhook(classWith(HOOKS, "render"), hooked)
        assertEquals(mapOf("render" to PROJECT), owners(seenByMixin))

        val afterMixin = classWith(PROJECT, "render", "render\$mixinextras\$wrapped\$5", "mixinextras\$bridge\$gluPerspective\$7", "other")
        assertEquals(
            mapOf(
                "render" to HOOKS,
                "render\$mixinextras\$wrapped\$5" to HOOKS,
                "mixinextras\$bridge\$gluPerspective\$7" to HOOKS,
                "other" to PROJECT,
            ),
            owners(RescalePerspective.rehook(afterMixin, hooked)),
        )
    }

    @Test
    fun `every call of a method with two is swapped both ways`() {
        val hooked = RescalePerspective.hookedMethods(classWith(PROJECT, "two"), classWith(HOOKS, "two"))
        assertEquals(setOf("two(IFJ)V"), hooked)
        assertEquals(mapOf("two" to "$PROJECT,$PROJECT"), owners(RescalePerspective.unhook(classWith(HOOKS, "two"), hooked)))
        assertEquals(mapOf("two" to "$HOOKS,$HOOKS"), owners(RescalePerspective.rehook(classWith(PROJECT, "two"), hooked)))
    }

    @Test
    fun `an unrelated method without the call does not block the others`() {
        val before = classWith(PROJECT, "render", "other")
        val after = classWith(HOOKS, "render")
        assertEquals(setOf("render(IFJ)V"), RescalePerspective.hookedMethods(before, after))
    }

    @Test
    fun `a wrapped body with a shared parameter and an unrelated bridge are handled`() {
        val bytes = classWith(PROJECT, "render\$mixinextras\$wrapped\$1", "mixinextras\$bridge\$other\$2")
        val rehooked = RescalePerspective.rehook(bytes, setOf("render(I)V"))
        assertEquals(mapOf("render\$mixinextras\$wrapped\$1" to HOOKS, "mixinextras\$bridge\$other\$2" to PROJECT), owners(rehooked))
    }

    @Test
    fun `a wrapped overload of another descriptor is left alone`() {
        val wrapped = classWith(PROJECT, "render\$mixinextras\$wrapped\$1")
        assertEquals(
            mapOf("render\$mixinextras\$wrapped\$1" to PROJECT),
            owners(RescalePerspective.rehook(wrapped, setOf("render(FJ)V"))),
        )
    }

    private fun classWith(owner: String, vararg methods: String): ByteArray {
        val writer = ClassWriter(0)
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "Test", null, "java/lang/Object", null)
        for (name in methods) {
            val visitor = writer.visitMethod(Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC, name, "(IFJ)V", null, null)
            visitor.visitCode()
            repeat(if (name.startsWith("two")) 2 else 1) {
                repeat(4) { visitor.visitInsn(Opcodes.FCONST_0) }
                visitor.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "gluPerspective", "(FFFF)V", false)
            }
            visitor.visitInsn(Opcodes.RETURN)
            visitor.visitMaxs(8, 4)
            visitor.visitEnd()
        }
        return writer.toByteArray()
    }

    private fun owners(bytes: ByteArray): Map<String, String> {
        val owners = HashMap<String, String>()
        ClassReader(bytes).accept(
            object : ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?): MethodVisitor =
                    object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitMethodInsn(opcode: Int, owner: String, method: String, methodDesc: String, itf: Boolean) {
                            owners.merge(name, owner) { a, b -> "$a,$b" }
                        }
                    }
            },
            0,
        )
        return owners
    }

    private companion object {
        const val PROJECT = "org/lwjgl/util/glu/Project"
        const val HOOKS = "com/aspectratio/mod/core/AspectRatioHooks"
    }
}

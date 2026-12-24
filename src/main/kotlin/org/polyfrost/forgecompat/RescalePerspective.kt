package org.polyfrost.forgecompat

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

/**
 * Rescale's coremod swaps every `Project.gluPerspective` call in GameRenderer for its own hook before Mixin runs,
 * so Fabric mods injecting at that call find no target. Mixin is shown the original call, and the hook goes back
 * afterwards in the methods Rescale edited and in MixinExtras bridges that hold the wrapped original call.
 */
internal object RescalePerspective {
    private const val PROJECT = "org/lwjgl/util/glu/Project"
    private const val HOOKS = "com/aspectratio/mod/core/AspectRatioHooks"
    private const val NAME = "gluPerspective"
    private const val DESC = "(FFFF)V"
    private const val BRIDGE_PREFIX = "mixinextras\$bridge\$$NAME\$"
    private const val WRAPPED = "\$mixinextras\$wrapped\$"

    /**
     * Name + descriptor of each method where Rescale swapped every original call for its hook, or empty.
     */
    fun hookedMethods(before: ByteArray, after: ByteArray): Set<String> {
        val originals = calls(before, PROJECT)
        val remaining = calls(after, PROJECT)
        return calls(after, HOOKS).filter { (method, count) -> count == originals[method] && method !in remaining }.keys
    }

    fun unhook(bytes: ByteArray, hooked: Set<String>): ByteArray = swap(bytes, HOOKS, PROJECT) { it in hooked }

    fun rehook(bytes: ByteArray, hooked: Set<String>): ByteArray =
        swap(bytes, PROJECT, HOOKS) { it in hooked || it.startsWith(BRIDGE_PREFIX) || isWrappedBody(it, hooked) }

    private fun isWrappedBody(method: String, hooked: Set<String>): Boolean {
        val at = method.indexOf(WRAPPED)
        if (at < 0) return false
        val name = method.substring(0, at)
        val open = method.indexOf('(')
        val close = method.indexOf(')')
        val params = method.substring(open + 1, close)
        val ret = method.substring(close)
        return hooked.any {
            it.startsWith("$name(") && it.endsWith(ret) && params.startsWith(it.substring(it.indexOf('(') + 1, it.indexOf(')')))
        }
    }

    private fun swap(bytes: ByteArray, from: String, to: String, inMethod: (String) -> Boolean): ByteArray {
        val reader = ClassReader(bytes)
        val writer = ClassWriter(reader, 0)
        reader.accept(
            object : ClassVisitor(Opcodes.ASM9, writer) {
                override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?): MethodVisitor? {
                    val visitor = super.visitMethod(access, name, desc, signature, exceptions)
                    if (!inMethod(name + desc)) return visitor
                    return object : MethodVisitor(Opcodes.ASM9, visitor) {
                        override fun visitMethodInsn(opcode: Int, owner: String, method: String, methodDesc: String, itf: Boolean) {
                            val match = opcode == Opcodes.INVOKESTATIC && owner == from && method == NAME && methodDesc == DESC
                            super.visitMethodInsn(opcode, if (match) to else owner, method, methodDesc, itf)
                        }
                    }
                }
            },
            0,
        )
        return writer.toByteArray()
    }

    private fun calls(bytes: ByteArray, owner: String): Map<String, Int> {
        val calls = HashMap<String, Int>()
        ClassReader(bytes).accept(
            object : ClassVisitor(Opcodes.ASM9) {
                override fun visitMethod(access: Int, name: String, desc: String, signature: String?, exceptions: Array<String>?): MethodVisitor =
                    object : MethodVisitor(Opcodes.ASM9) {
                        override fun visitMethodInsn(opcode: Int, callOwner: String, method: String, methodDesc: String, itf: Boolean) {
                            if (opcode == Opcodes.INVOKESTATIC && callOwner == owner && method == NAME && methodDesc == DESC) {
                                calls.merge(name + desc, 1, Int::plus)
                            }
                        }
                    }
            },
            ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES,
        )
        return calls
    }
}

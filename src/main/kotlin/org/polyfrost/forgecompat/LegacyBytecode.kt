package org.polyfrost.forgecompat

import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.AbstractInsnNode
import org.objectweb.asm.tree.LdcInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.TypeInsnNode

internal object LegacyBytecode {
    @JvmStatic
    fun apply(method: MethodNode) {
        for (insn in method.instructions.toArray()) {
            if (insn is MethodInsnNode && fixToArrayCast(method, insn)) method.maxStack++
        }
    }

    private fun fixToArrayCast(method: MethodNode, call: MethodInsnNode): Boolean {
        if (call.name != "toArray" || call.desc != "()[Ljava/lang/Object;" || call.opcode == Opcodes.INVOKESTATIC ||
            call.opcode == Opcodes.INVOKESPECIAL || !isCollection(call.owner)
        ) {
            return false
        }
        val cast = nextInsn(call)
        if (cast !is TypeInsnNode || cast.opcode != Opcodes.CHECKCAST || !cast.desc.startsWith("[") || cast.desc == "[Ljava/lang/Object;") return false
        method.instructions.insertBefore(call, LdcInsnNode(Type.getType(cast.desc)))
        method.instructions.set(
            call,
            MethodInsnNode(
                Opcodes.INVOKESTATIC,
                "org/polyfrost/forgecompat/Hooks",
                "toArray",
                "(Ljava/util/Collection;Ljava/lang/Class;)[Ljava/lang/Object;",
                false,
            ),
        )
        return true
    }

    private fun isCollection(owner: String): Boolean {
        if (!owner.startsWith("java/util/") && !owner.startsWith("com/google/common/collect/")) return false
        return try {
            Collection::class.java.isAssignableFrom(Class.forName(owner.replace('/', '.'), false, LegacyBytecode::class.java.classLoader))
        } catch (_: ClassNotFoundException) {
            false
        } catch (_: LinkageError) {
            false
        }
    }

    private fun nextInsn(insn: AbstractInsnNode): AbstractInsnNode? {
        var next = insn.next
        while (next != null && next.opcode < 0) next = next.next
        return next
    }
}

package org.polyfrost.forgecompat

import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldInsnNode
import org.objectweb.asm.tree.FieldNode
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.InsnNode
import org.objectweb.asm.tree.IntInsnNode
import org.objectweb.asm.tree.JumpInsnNode
import org.objectweb.asm.tree.LabelNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.objectweb.asm.tree.TypeInsnNode
import org.objectweb.asm.tree.VarInsnNode

internal object ForgePatches {
    private const val MOUSE_PRE = "net/minecraftforge/client/event/GuiScreenEvent\$MouseInputEvent\$Pre"
    private const val EVENT_BUS = "net/minecraftforge/fml/common/eventhandler/EventBus"
    private const val FONT_RESOURCE_STREAM = "getResourceInputStream"

    @JvmStatic
    fun apply(node: ClassNode) {
        val mappings = ForgeCompat.mappings()
        when (node.name) {
            mappings.mcpToRuntime("net/minecraft/client/renderer/OpenGlHelper") -> trackLightmap(node, mappings)
            mappings.mcpToRuntime("net/minecraft/potion/Potion") -> patchPotion(node, mappings)
            mappings.mcpToRuntime("net/minecraft/client/gui/GuiScreen") -> postMouseInput(node, mappings)
        }
    }

    private fun trackLightmap(node: ClassNode, mappings: Mappings) {
        val lightmapUnit = mappings.srgToRuntime("field_77476_b")
        node.fields.add(FieldNode(Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC, "lastBrightnessX", "F", null, null))
        node.fields.add(FieldNode(Opcodes.ACC_PUBLIC or Opcodes.ACC_STATIC, "lastBrightnessY", "F", null, null))
        val skip = LabelNode()
        val hook = InsnList()
        hook.add(VarInsnNode(Opcodes.ILOAD, 0))
        hook.add(FieldInsnNode(Opcodes.GETSTATIC, node.name, lightmapUnit, "I"))
        hook.add(JumpInsnNode(Opcodes.IF_ICMPNE, skip))
        hook.add(VarInsnNode(Opcodes.FLOAD, 1))
        hook.add(FieldInsnNode(Opcodes.PUTSTATIC, node.name, "lastBrightnessX", "F"))
        hook.add(VarInsnNode(Opcodes.FLOAD, 2))
        hook.add(FieldInsnNode(Opcodes.PUTSTATIC, node.name, "lastBrightnessY", "F"))
        hook.add(skip)
        method(node, mappings.srgToRuntime("func_77475_a"), "(IFF)V").instructions.insert(hook)
    }

    private fun patchPotion(node: ClassNode, mappings: Mappings) {
        val identifier = mappings.mcpToRuntime("net/minecraft/util/ResourceLocation")
        val init = MethodNode(Opcodes.ACC_PROTECTED, "<init>", "(L$identifier;ZI)V", null, null)
        init.instructions.add(VarInsnNode(Opcodes.ALOAD, 0))
        init.instructions.add(MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/forgecompat/Hooks", "nextPotionId", "()I", false))
        init.instructions.add(VarInsnNode(Opcodes.ALOAD, 1))
        init.instructions.add(VarInsnNode(Opcodes.ILOAD, 2))
        init.instructions.add(VarInsnNode(Opcodes.ILOAD, 3))
        init.instructions.add(MethodInsnNode(Opcodes.INVOKESPECIAL, node.name, "<init>", "(IL$identifier;ZI)V", false))
        init.instructions.add(InsnNode(Opcodes.RETURN))
        init.maxStack = 5
        init.maxLocals = 4
        node.methods.add(init)
        for (insn in method(node, "<clinit>", "()V").instructions.toArray()) {
            if (insn !is IntInsnNode || insn.operand != 32) continue
            val array = insn.next
            if (array is TypeInsnNode && array.opcode == Opcodes.ANEWARRAY && array.desc == node.name) {
                insn.setOpcode(Opcodes.SIPUSH)
                insn.operand = 256
                break
            }
        }
    }

    private fun postMouseInput(node: ClassNode, mappings: Mappings) {
        val screen = node.name
        val handleMouseInput = mappings.srgToRuntime("func_146274_d")
        val handleInput = method(node, mappings.srgToRuntime("func_146269_k"), "()V")
        for (call in handleInput.instructions.toArray()) {
            if (call !is MethodInsnNode || call.owner != screen || call.name != handleMouseInput) continue
            val skip = LabelNode()
            val end = LabelNode()
            val before = InsnList()
            before.add(FieldInsnNode(Opcodes.GETSTATIC, "net/minecraftforge/common/MinecraftForge", "EVENT_BUS", "L$EVENT_BUS;"))
            before.add(TypeInsnNode(Opcodes.NEW, MOUSE_PRE))
            before.add(InsnNode(Opcodes.DUP))
            before.add(VarInsnNode(Opcodes.ALOAD, 0))
            before.add(MethodInsnNode(Opcodes.INVOKESPECIAL, MOUSE_PRE, "<init>", "(L$screen;)V", false))
            before.add(MethodInsnNode(Opcodes.INVOKEVIRTUAL, EVENT_BUS, "post", "(Lnet/minecraftforge/fml/common/eventhandler/Event;)Z", false))
            before.add(JumpInsnNode(Opcodes.IFNE, skip))
            handleInput.instructions.insertBefore(call, before)
            val after = InsnList()
            after.add(JumpInsnNode(Opcodes.GOTO, end))
            after.add(skip)
            after.add(InsnNode(Opcodes.POP))
            after.add(end)
            handleInput.instructions.insert(call, after)
        }
    }

    fun applyFontRenderer(bytes: ByteArray): ByteArray {
        val mappings = ForgeCompat.mappings()
        val node = ClassNode()
        ClassReader(bytes).accept(node, 0)
        val minecraft = mappings.mcpToRuntime("net/minecraft/client/Minecraft")
        val identifier = mappings.mcpToRuntime("net/minecraft/util/ResourceLocation")
        val resourceManager = mappings.mcpToRuntime("net/minecraft/client/resources/IResourceManager")
        val resource = mappings.mcpToRuntime("net/minecraft/client/resources/IResource")
        val getInstance = mappings.srgToRuntime("func_71410_x")
        val getResourceManager = mappings.srgToRuntime("func_110442_L")
        val getResource = mappings.srgToRuntime("func_110536_a")
        val getInputStream = mappings.srgToRuntime("func_110527_b")
        val streamDesc = "(L$identifier;)Ljava/io/InputStream;"

        val stream = MethodNode(Opcodes.ACC_PROTECTED, FONT_RESOURCE_STREAM, streamDesc, null, arrayOf("java/io/IOException"))
        stream.instructions.add(MethodInsnNode(Opcodes.INVOKESTATIC, minecraft, getInstance, "()L$minecraft;", false))
        stream.instructions.add(MethodInsnNode(Opcodes.INVOKEVIRTUAL, minecraft, getResourceManager, "()L$resourceManager;", false))
        stream.instructions.add(VarInsnNode(Opcodes.ALOAD, 1))
        stream.instructions.add(MethodInsnNode(Opcodes.INVOKEINTERFACE, resourceManager, getResource, "(L$identifier;)L$resource;", true))
        stream.instructions.add(MethodInsnNode(Opcodes.INVOKEINTERFACE, resource, getInputStream, "()Ljava/io/InputStream;", true))
        stream.instructions.add(InsnNode(Opcodes.ARETURN))
        stream.maxStack = 2
        stream.maxLocals = 2
        node.methods.add(stream)

        val glState = mappings.mcpToRuntime("net/minecraft/client/renderer/GlStateManager")
        val alpha = MethodNode(Opcodes.ACC_PUBLIC, "enableAlpha", "()V", null, null)
        alpha.instructions.add(MethodInsnNode(Opcodes.INVOKESTATIC, glState, mappings.srgToRuntime("func_179141_d"), "()V", false))
        alpha.instructions.add(InsnNode(Opcodes.RETURN))
        alpha.maxLocals = 1
        node.methods.add(alpha)

        for (methodName in arrayOf(mappings.srgToRuntime("func_111272_d"), mappings.srgToRuntime("func_98306_d"))) {
            val instructions = method(node, methodName, "()V").instructions
            for (call in instructions.toArray()) {
                if (call !is MethodInsnNode) continue
                val next = call.next as? MethodInsnNode ?: continue
                if (call.owner == minecraft && call.name == getInstance && next.name == getResourceManager) {
                    instructions.set(call, VarInsnNode(Opcodes.ALOAD, 0))
                    instructions.remove(next)
                } else if (call.owner == resourceManager && call.name == getResource && next.name == getInputStream) {
                    instructions.set(call, MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, FONT_RESOURCE_STREAM, streamDesc, false))
                    instructions.remove(next)
                }
            }
        }
        val writer = ClassWriter(0)
        node.accept(writer)
        return writer.toByteArray()
    }

    private fun method(node: ClassNode, name: String?, desc: String): MethodNode {
        for (method in node.methods) {
            if (method.name == name && method.desc == desc) return method
        }
        error("Missing ${node.name}.$name$desc")
    }
}

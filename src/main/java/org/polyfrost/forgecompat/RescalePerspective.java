package org.polyfrost.forgecompat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Rescale's coremod swaps every {@code Project.gluPerspective} call in GameRenderer for its own hook before Mixin runs,
 * so Fabric mods injecting at that call find no target. Mixin is shown the original call, and the hook goes back
 * afterwards in the methods Rescale edited and in MixinExtras bridges that hold the wrapped original call.
 */
final class RescalePerspective {
    private static final String PROJECT = "org/lwjgl/util/glu/Project";
    private static final String HOOKS = "com/aspectratio/mod/core/AspectRatioHooks";
    private static final String NAME = "gluPerspective";
    private static final String DESC = "(FFFF)V";
    private static final String BRIDGE_PREFIX = "mixinextras$bridge$";

    private RescalePerspective() {
    }

    /** Name + descriptor of each method where Rescale swapped every original call for its hook, or empty. */
    static Set<String> hookedMethods(byte[] before, byte[] after) {
        Map<String, Integer> hooked = calls(after, HOOKS);
        if (hooked.isEmpty() || !hooked.equals(calls(before, PROJECT)) || !calls(after, PROJECT).isEmpty()) return Set.of();
        return hooked.keySet();
    }

    static byte[] unhook(byte[] bytes) {
        return swap(bytes, HOOKS, PROJECT, method -> true);
    }

    static byte[] rehook(byte[] bytes, Set<String> hooked) {
        return swap(bytes, PROJECT, HOOKS, method -> hooked.contains(method) || method.startsWith(BRIDGE_PREFIX));
    }

    private static byte[] swap(byte[] bytes, String from, String to, Predicate<String> inMethod) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor visitor = super.visitMethod(access, name, desc, signature, exceptions);
                if (!inMethod.test(name + desc)) return visitor;
                return new MethodVisitor(Opcodes.ASM9, visitor) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String methodDesc, boolean itf) {
                        boolean match = opcode == Opcodes.INVOKESTATIC && owner.equals(from) && method.equals(NAME) && methodDesc.equals(DESC);
                        super.visitMethodInsn(opcode, match ? to : owner, method, methodDesc, itf);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    private static Map<String, Integer> calls(byte[] bytes, String owner) {
        Map<String, Integer> calls = new HashMap<>();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String callOwner, String method, String methodDesc, boolean itf) {
                        if (opcode == Opcodes.INVOKESTATIC && callOwner.equals(owner) && method.equals(NAME) && methodDesc.equals(DESC)) {
                            calls.merge(name + desc, 1, Integer::sum);
                        }
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return calls;
    }
}

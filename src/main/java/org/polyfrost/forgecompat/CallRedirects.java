package org.polyfrost.forgecompat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Coremods redirect static calls to their own hooks before Mixin runs, so injectors of Fabric mods can't find the
 * original call. These redirects are undone for Mixin and applied again to its output.
 */
final class CallRedirects {
    private CallRedirects() {
    }

    /** original call -> hook, for calls that were redirected everywhere in the class, method by method */
    static Map<Handle, Handle> find(byte[] before, byte[] after, Predicate<String> hookOwner) {
        Map<Handle, Map<String, Integer>> old = staticCalls(before);
        Map<Handle, Map<String, Integer>> current = staticCalls(after);
        Map<Handle, Handle> redirects = new HashMap<>();
        for (Map.Entry<Handle, Map<String, Integer>> added : current.entrySet()) {
            Handle hook = added.getKey();
            if (old.containsKey(hook) || !hookOwner.test(hook.getOwner())) continue;
            List<Handle> originals = old.entrySet().stream()
                    .filter(call -> !current.containsKey(call.getKey()) && call.getValue().equals(added.getValue()) && call.getKey().getDesc().equals(hook.getDesc()))
                    .map(Map.Entry::getKey)
                    .toList();
            if (originals.size() == 1 && redirects.putIfAbsent(originals.getFirst(), hook) != null) return Map.of();
        }
        return redirects;
    }

    static Map<Handle, Handle> invert(Map<Handle, Handle> redirects) {
        Map<Handle, Handle> inverse = new HashMap<>();
        redirects.forEach((original, hook) -> inverse.put(hook, original));
        return inverse;
    }

    static byte[] apply(byte[] bytes, Map<Handle, Handle> redirects) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String methodDesc, boolean itf) {
                        Handle to = opcode == Opcodes.INVOKESTATIC ? redirects.get(call(owner, method, methodDesc, itf)) : null;
                        if (to == null) super.visitMethodInsn(opcode, owner, method, methodDesc, itf);
                        else super.visitMethodInsn(opcode, to.getOwner(), to.getName(), to.getDesc(), to.isInterface());
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    /** call -> how often each method (name + desc) makes it */
    private static Map<Handle, Map<String, Integer>> staticCalls(byte[] bytes) {
        Map<Handle, Map<String, Integer>> calls = new HashMap<>();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String methodDesc, boolean itf) {
                        if (opcode != Opcodes.INVOKESTATIC) return;
                        calls.computeIfAbsent(call(owner, method, methodDesc, itf), k -> new HashMap<>()).merge(name + desc, 1, Integer::sum);
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return calls;
    }

    private static Handle call(String owner, String name, String desc, boolean itf) {
        return new Handle(Opcodes.H_INVOKESTATIC, owner, name, desc, itf);
    }
}

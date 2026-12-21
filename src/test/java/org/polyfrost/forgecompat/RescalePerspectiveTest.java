package org.polyfrost.forgecompat;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RescalePerspectiveTest {
    private static final String PROJECT = "org/lwjgl/util/glu/Project";
    private static final String HOOKS = "com/aspectratio/mod/core/AspectRatioHooks";

    @Test
    void mixinSeesTheOriginalCallAndTheHookComesBackAfterwards() {
        Set<String> hooked = RescalePerspective.hookedMethods(classWith(PROJECT, "render"), classWith(HOOKS, "render"));
        assertEquals(Set.of("render(IFJ)V"), hooked);

        byte[] seenByMixin = RescalePerspective.unhook(classWith(HOOKS, "render"), hooked);
        assertEquals(Map.of("render", PROJECT), owners(seenByMixin));

        byte[] afterMixin = classWith(PROJECT, "render", "render$mixinextras$wrapped$5", "mixinextras$bridge$gluPerspective$7", "other");
        assertEquals(Map.of(
                "render", HOOKS,
                "render$mixinextras$wrapped$5", HOOKS,
                "mixinextras$bridge$gluPerspective$7", HOOKS,
                "other", PROJECT), owners(RescalePerspective.rehook(afterMixin, hooked)));
    }

    @Test
    void everyCallOfAMethodWithTwoIsSwappedBothWays() {
        Set<String> hooked = RescalePerspective.hookedMethods(classWith(PROJECT, "two"), classWith(HOOKS, "two"));
        assertEquals(Set.of("two(IFJ)V"), hooked);
        assertEquals(Map.of("two", PROJECT + "," + PROJECT), owners(RescalePerspective.unhook(classWith(HOOKS, "two"), hooked)));
        assertEquals(Map.of("two", HOOKS + "," + HOOKS), owners(RescalePerspective.rehook(classWith(PROJECT, "two"), hooked)));
    }

    @Test
    void anUnrelatedMethodWithoutTheCallDoesNotBlockTheOthers() {
        byte[] before = classWith(PROJECT, "render", "other");
        byte[] after = classWith(HOOKS, "render");
        assertEquals(Set.of("render(IFJ)V"), RescalePerspective.hookedMethods(before, after));
    }

    @Test
    void aWrappedBodyWithASharedParameterAndAnUnrelatedBridgeAreHandled() {
        byte[] bytes = classWith(PROJECT, "render$mixinextras$wrapped$1", "mixinextras$bridge$other$2");
        bytes = RescalePerspective.rehook(bytes, Set.of("render(I)V"));
        assertEquals(Map.of("render$mixinextras$wrapped$1", HOOKS, "mixinextras$bridge$other$2", PROJECT), owners(bytes));
    }

    @Test
    void aWrappedOverloadOfAnotherDescriptorIsLeftAlone() {
        byte[] wrapped = classWith(PROJECT, "render$mixinextras$wrapped$1");
        assertEquals(Map.of("render$mixinextras$wrapped$1", PROJECT),
                owners(RescalePerspective.rehook(wrapped, Set.of("render(FJ)V"))));
    }

    private static byte[] classWith(String owner, String... methods) {
        ClassWriter writer = new ClassWriter(0);
        writer.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "Test", null, "java/lang/Object", null);
        for (String name : methods) {
            MethodVisitor visitor = writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name, "(IFJ)V", null, null);
            visitor.visitCode();
            for (int call = 0; call < (name.startsWith("two") ? 2 : 1); call++) {
                for (int i = 0; i < 4; i++) visitor.visitInsn(Opcodes.FCONST_0);
                visitor.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "gluPerspective", "(FFFF)V", false);
            }
            visitor.visitInsn(Opcodes.RETURN);
            visitor.visitMaxs(8, 4);
            visitor.visitEnd();
        }
        return writer.toByteArray();
    }

    private static Map<String, String> owners(byte[] bytes) {
        Map<String, String> owners = new HashMap<>();
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String methodDesc, boolean itf) {
                        owners.merge(name, owner, (a, b) -> a + "," + b);
                    }
                };
            }
        }, 0);
        return owners;
    }
}

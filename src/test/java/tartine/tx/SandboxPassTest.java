package tartine.tx;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import tartine.guest.SandboxDenied;

/** Direct pins for the translation-time sandbox pass. */
class SandboxPassTest {
    @Test
    void deniedTypeClassLiteralsStayInertTokens() {
        ClassWriter writer = new ClassWriter(0);
        SandboxPass pass = new SandboxPass(writer, name -> false);
        assertDoesNotThrow(() -> {
            pass.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Literals",
                    null, "java/lang/Object", null);
            MethodVisitor method = pass.visitMethod(
                    Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "literal",
                    "()Ljava/lang/Class;", null, null);
            method.visitCode();
            method.visitLdcInsn(Type.getObjectType(
                    "java/io/ObjectInputStream"));
            method.visitInsn(Opcodes.ARETURN);
            method.visitMaxs(1, 0);
            method.visitEnd();
            pass.visitEnd();
        });

        // The literal is still emitted, so the guest sees the class token;
        // member access and construction remain behind GuestReflect.
        AtomicBoolean seen = new AtomicBoolean();
        ClassReader reader = new ClassReader(writer.toByteArray());
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name,
                    String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitLdcInsn(Object value) {
                        assertEquals(Type.getObjectType(
                                "java/io/ObjectInputStream"), value);
                        seen.set(true);
                    }
                };
            }
        }, 0);
        assertTrue(seen.get());
    }

    @Test
    void androidCryptoFactoriesRouteThroughGuestCrypto() {
        ClassWriter writer = new ClassWriter(0);
        SandboxPass pass = new SandboxPass(writer, name -> false);
        pass.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Crypto",
                null, "java/lang/Object", null);
        MethodVisitor method = pass.visitMethod(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "crypto", "()V",
                null, null);
        method.visitCode();
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/security/KeyStore",
                "getInstance", "(Ljava/lang/String;)Ljava/security/KeyStore;",
                false);
        method.visitInsn(Opcodes.POP);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "javax/crypto/KeyGenerator",
                "getInstance", "(Ljava/lang/String;)Ljavax/crypto/KeyGenerator;",
                false);
        method.visitInsn(Opcodes.POP);
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "javax/crypto/Cipher",
                "getInstance", "(Ljava/lang/String;)Ljavax/crypto/Cipher;",
                false);
        method.visitInsn(Opcodes.POP);
        method.visitInsn(Opcodes.RETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        pass.visitEnd();

        List<String> calls = new ArrayList<>();
        new ClassReader(writer.toByteArray()).accept(new ClassVisitor(
                Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name,
                    String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner,
                            String name, String descriptor, boolean isInterface) {
                        calls.add(owner + "." + name + descriptor);
                    }
                };
            }
        }, 0);
        assertEquals(List.of(
                "tartine/guest/GuestCrypto.getKeyStoreInstance"
                        + "(Ljava/lang/String;)Ljava/security/KeyStore;",
                "tartine/guest/GuestCrypto.getKeyGenerator"
                        + "(Ljava/lang/String;)Ljavax/crypto/KeyGenerator;",
                "tartine/guest/GuestCrypto.getInstance"
                        + "(Ljava/lang/String;)Ljavax/crypto/Cipher;"), calls);
    }

    @Test
    void securityManagerConstructionStaysDenied() {
        ClassWriter writer = new ClassWriter(0);
        SandboxPass pass = new SandboxPass(writer, name -> false);
        pass.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Security",
                null, "java/lang/Object", null);
        MethodVisitor method = pass.visitMethod(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "create", "()V",
                null, null);
        method.visitCode();

        assertThrows(SandboxDenied.class, () -> method.visitTypeInsn(
                Opcodes.NEW, "java/lang/SecurityManager"));
    }

    @Test
    void securityManagerProbeRoutesToTheNullGuestFacade() {
        ClassWriter writer = new ClassWriter(0);
        SandboxPass pass = new SandboxPass(writer, name -> false);
        pass.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, "test/Security",
                null, "java/lang/Object", null);
        MethodVisitor method = pass.visitMethod(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "securityManager",
                "()Ljava/lang/SecurityManager;", null, null);
        method.visitCode();
        method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System",
                "getSecurityManager", "()Ljava/lang/SecurityManager;", false);
        method.visitInsn(Opcodes.ARETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        pass.visitEnd();

        AtomicBoolean routed = new AtomicBoolean();
        new ClassReader(writer.toByteArray()).accept(new ClassVisitor(
                Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name,
                    String descriptor, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner,
                            String name, String descriptor, boolean isInterface) {
                        routed.set(owner.equals("tartine/guest/GuestSystem")
                                && name.equals("getSecurityManager")
                                && descriptor.equals(
                                        "()Ljava/lang/SecurityManager;"));
                    }
                };
            }
        }, 0);
        assertTrue(routed.get());
    }
}

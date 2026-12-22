package org.scex.slashbladelegacy;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Let existing addons call the record constructors of earlier releases, with newer fields at their codec defaults. */
public final class BladeStateConstructorPatch {
    private static final String OWNER = "mods/flammpfeil/slashblade/capability/slashblade/BladeStateData";
    private static final String ID = "Lnet/minecraft/resources/ResourceLocation;", OPTIONAL = "Ljava/util/Optional;",
            VEC3 = "Lnet/minecraft/world/phys/Vec3;";
    /** Layout 0 is Resharped 2.0.x, 1 is 2.1.x to 2.2.1, 2 is 2.2.2 and later. A new field is one more row and layout. */
    private static final int LATEST = 2;
    private record Field(String name, String descriptor, int since) {}
    private static final List<Field> FIELDS = List.of(
            new Field("translationKey", "Ljava/lang/String;", 0), new Field("baseAttackModifier", "F", 0),
            new Field("proudSoul", "I", 0), new Field("killCount", "I", 0), new Field("refine", "I", 0),
            new Field("broken", "Z", 0), new Field("sealed", "Z", 0), new Field("slashArtsKey", ID, 0),
            new Field("defaultBewitched", "Z", 0), new Field("defaultSwordTypes", OPTIONAL, 1),
            new Field("destructable", "Z", 1), new Field("comboRoot", ID, 0),
            new Field("carryType", "Lmods/flammpfeil/slashblade/client/renderer/CarryType;", 0),
            new Field("effectColor", "I", 0), new Field("effectColorInverse", "Z", 0), new Field("adjust", VEC3, 0),
            new Field("firstPersonOffset", VEC3, 2), new Field("texture", OPTIONAL, 0), new Field("model", OPTIONAL, 0),
            new Field("specialEffects", "Ljava/util/List;", 0));
    private BladeStateConstructorPatch() {}

    /** Returns the number of restored constructors. An unknown record layout is left unchanged. */
    public static int apply(ClassNode node) {
        if (!node.name.equals(OWNER) || (node.access & Opcodes.ACC_RECORD) == 0 || node.recordComponents == null) return 0;
        int layout = LATEST;
        while (layout > 0 && !matches(node, layout)) layout--;
        if (layout == 0 || !declares(node, constructor(layout))) return 0;
        int restored = 0;
        for (int old = 0; old < layout; old++) {
            if (declares(node, constructor(old))) continue;
            node.methods.add(bridge(old, layout));
            restored++;
        }
        return restored;
    }

    private static List<Field> fields(int layout) {
        return FIELDS.stream().filter(field -> field.since <= layout).toList();
    }
    private static String constructor(int layout) {
        var descriptor = new StringBuilder("(");
        for (var field : fields(layout)) descriptor.append(field.descriptor);
        return descriptor.append(")V").toString();
    }
    private static boolean matches(ClassNode node, int layout) {
        var fields = fields(layout);
        if (node.recordComponents.size() != fields.size()) return false;
        for (int i = 0; i < fields.size(); i++) {
            var component = node.recordComponents.get(i);
            if (!component.name.equals(fields.get(i).name) || !component.descriptor.equals(fields.get(i).descriptor)) return false;
        }
        return true;
    }
    private static boolean declares(ClassNode node, String constructor) {
        return node.methods.stream().anyMatch(method -> method.name.equals("<init>") && method.desc.equals(constructor)
                && (method.access & Opcodes.ACC_PUBLIC) != 0);
    }
    private static MethodNode bridge(int old, int layout) {
        var bridge = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", constructor(old), null, null);
        bridge.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1, stack = 1;
        for (var field : fields(layout)) {
            var type = Type.getType(field.descriptor);
            stack += type.getSize();
            if (field.since <= old) {
                bridge.instructions.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
                slot += type.getSize();
            } else switch (field.descriptor) {
                case OPTIONAL -> bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Optional", "empty", "()Ljava/util/Optional;", false));
                case "Z" -> bridge.instructions.add(new InsnNode(Opcodes.ICONST_0));
                case VEC3 -> bridge.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/phys/Vec3", "ZERO", VEC3));
                default -> throw new IllegalStateException("No default for " + field.name);
            }
        }
        bridge.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, OWNER, "<init>", constructor(layout), false));
        bridge.instructions.add(new InsnNode(Opcodes.RETURN));
        bridge.maxStack = stack;
        bridge.maxLocals = slot;
        return bridge;
    }
}

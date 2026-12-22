package org.scex.slashbladelegacy;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/**
 * 重锋 1.9.66 起，启用左键连段的刀会让客户端取消原版攻击。旧模式的连段仍需要这次攻击，因此旧模式下返回 false。
 * 编译所用的重锋没有该接口方法，无法在 mixin 中写 super 调用，所以直接生成覆盖方法。
 */
public final class LeftClickOwnerPatch {
    public static final String INTERFACE="mods/flammpfeil/slashblade/capability/slashblade/ISlashBladeState";
    private static final String NAME="acceptsLeftClickCombo";
    private static final String DESCRIPTOR="(Lnet/minecraft/world/entity/LivingEntity;)Z";
    private LeftClickOwnerPatch() {}

    /** 接口没有该默认方法，或目标类已自行实现时不改动。 */
    public static boolean apply(ClassNode state,ClassNode api) {
        boolean present=api.methods.stream().anyMatch(m->m.name.equals(NAME) && m.desc.equals(DESCRIPTOR)
                && (m.access & (Opcodes.ACC_ABSTRACT|Opcodes.ACC_STATIC))==0);
        if(!present || !state.interfaces.contains(INTERFACE)
                || state.methods.stream().anyMatch(m->m.name.equals(NAME) && m.desc.equals(DESCRIPTOR)))return false;
        var method=new MethodNode(Opcodes.ACC_PUBLIC,NAME,DESCRIPTOR,null,null);var upstream=new LabelNode();
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD,1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,"org/scex/slashbladelegacy/LeftClickOwnerPatch","owns",DESCRIPTOR,false));
        method.instructions.add(new JumpInsnNode(Opcodes.IFEQ,upstream));
        method.instructions.add(new InsnNode(Opcodes.ICONST_0));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        method.instructions.add(upstream);
        method.instructions.add(new FrameNode(Opcodes.F_SAME,0,null,0,null));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD,0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD,1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL,INTERFACE,NAME,DESCRIPTOR,true));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        method.maxStack=2;method.maxLocals=2;state.methods.add(method);return true;
    }
    /** 由生成的方法调用。 */
    public static boolean owns(LivingEntity user) {return user instanceof Player && LegacyMode.legacy(user);}
}

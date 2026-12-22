package org.scex.slashbladelegacy.mixin;

import mods.flammpfeil.slashblade.util.AttackManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.scex.slashbladelegacy.LegacyManagedMelee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 重锋 1.9.66 起范围攻击直接调用带伤害源的重载，绕过五参入口。附属显式传入伤害源时，仍由重锋结算。
 * 独立成类并由插件按签名决定是否应用：旧版重锋没有该重载时，可选注入会退化为只按方法名匹配。
 */
@Mixin(value=AttackManager.class,remap=false)
public abstract class LegacyManagedMeleeSourceMixin {
    @Inject(method="doMeleeAttack(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;ZZFLnet/minecraft/world/damagesource/DamageSource;)V",
            at=@At("HEAD"),cancellable=true,require=1)
    private static void legacyCompat$managedMeleeSource(LivingEntity user,Entity target,boolean force,boolean reset,float ratio,
                                                        net.minecraft.world.damagesource.DamageSource source,CallbackInfo ci) {
        if(source==null && LegacyManagedMelee.handle(user,target,reset,ratio))ci.cancel();
    }
}

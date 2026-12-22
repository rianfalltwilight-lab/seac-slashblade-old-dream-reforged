package org.scex.slashbladelegacy.contracts;

import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.function.Consumer;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.util.AttackManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import org.scex.slashbladelegacy.*;

/** 重锋 1.9.66 起新增的入口。编译所用的 1.9.65 没有它们，因此通过反射调用；旧版只检查两个版本共有的入口。 */
final class UpstreamApiContracts {
    static void run(ServerPlayer player,Map<String,Object> report) {
        var rows=new LinkedHashMap<String,Object>();report.put("upstream_api",rows);
        try {areaAttack(player,rows);rows.put("left_click_owner",leftClick(player));}
        catch(InvocationTargetException failure) {throw new AssertionError("Upstream API: "+failure.getCause(),failure.getCause());}
        catch(ReflectiveOperationException failure) {throw new AssertionError("Upstream API: "+failure,failure);}
    }

    private static void areaAttack(ServerPlayer player,Map<String,Object> rows) throws ReflectiveOperationException {
        var held=player.getMainHandItem();var position=player.position();var blade=ContractItems.blade();
        player.setItemInHand(InteractionHand.MAIN_HAND,blade);player.setPos(8,160,8);player.setYRot(0);player.setXRot(0);player.setOnGround(true);player.fallDistance=0;player.setSprinting(false);player.removeAllEffects();
        BladeStateAccess.of(blade).orElseThrow().setComboSeq(new ResourceLocation("slashblade:judgement_cut"));
        var target=EntityType.ZOMBIE.create(player.level());target.setNoAi(true);target.setNoGravity(true);target.getAttribute(Attributes.ARMOR).setBaseValue(0);target.setPos(8,160,10);
        var seen=new ArrayList<DamageSource>();Consumer<LivingAttackEvent> observe=e->{if(e.getEntity()==target)seen.add(e.getSource());};
        try {
            player.level().addFreshEntity(target);MinecraftForge.EVENT_BUS.addListener(observe);check(LegacyMode.legacy(player),"legacy player fixture");
            float direct=hit(player,target,()->AttackManager.doMeleeAttack(player,target,true,true,2));
            float area=hit(player,target,()->AttackManager.areaAttack(player,e->{},2,true,true,true));
            rows.put("direct",direct);rows.put("area",area);
            check(direct==6,"direct SA melee uses legacy damage: "+direct);
            check(area==direct,"area SA melee uses the same legacy damage: "+area+" / "+direct);
            java.lang.reflect.Method explicit;
            try {explicit=AttackManager.class.getMethod("areaAttack",LivingEntity.class,Consumer.class,float.class,boolean.class,boolean.class,boolean.class,List.class,DamageSource.class);}
            catch(NoSuchMethodException older) {rows.put("explicit_source","older SlashBlade");return;}
            // 附属明确指定伤害来源时，按附属的来源结算，不改写成旧版普通攻击。
            var source=player.damageSources().indirectMagic(player,player);seen.clear();
            target.setHealth(20);target.invulnerableTime=0;target.setPos(8,160,10);Consumer<LivingEntity> before=e->{};
            explicit.invoke(null,player,before,2f,true,true,true,null,source);
            check(seen.size()==1 && seen.get(0)==source,"explicit damage source is preserved");rows.put("explicit_source",true);
        } finally {MinecraftForge.EVENT_BUS.unregister(observe);target.discard();player.setItemInHand(InteractionHand.MAIN_HAND,held);player.setPos(position);}
    }
    private static float hit(ServerPlayer player,LivingEntity target,Runnable attack) {
        target.setHealth(20);target.invulnerableTime=0;target.setDeltaMovement(Vec3.ZERO);target.setPos(8,160,10);LegacyDamage.update(player);attack.run();return 20-target.getHealth();
    }

    /** 旧模式由旧版连段接管左键；若仍接受上游的左键连招，客户端会取消普通攻击，左键便打不中目标。 */
    private static Object leftClick(ServerPlayer player) throws ReflectiveOperationException {
        java.lang.reflect.Method accepts;
        try {accepts=ISlashBladeState.class.getMethod("acceptsLeftClickCombo",LivingEntity.class);}
        catch(NoSuchMethodException older) {return "older SlashBlade";}
        var held=player.getMainHandItem();var blade=ContractItems.blade();player.setItemInHand(InteractionHand.MAIN_HAND,blade);
        var data=player.getPersistentData();boolean modern=data.getBoolean(LegacyMode.MODERN);
        try {
            var state=BladeStateAccess.of(blade).orElseThrow();state.setBroken(false);state.setSealed(false);state.setComboRoot(Contracts.LEFT_CLICK_COMBO.getId());
            data.putBoolean(LegacyMode.MODERN,true);check((boolean)accepts.invoke(state,player),"modern player keeps upstream left-click combos");
            data.putBoolean(LegacyMode.MODERN,false);check(!(boolean)accepts.invoke(state,player),"legacy player keeps the old left-click hit");
            return true;
        } finally {data.putBoolean(LegacyMode.MODERN,modern);player.setItemInHand(InteractionHand.MAIN_HAND,held);}
    }
    private static void check(boolean value,String message) {if(!value)throw new AssertionError("Upstream API: "+message);}
}

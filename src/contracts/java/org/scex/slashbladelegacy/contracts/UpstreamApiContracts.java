package org.scex.slashbladelegacy.contracts;

import java.util.*;
import java.util.function.Consumer;
import mods.flammpfeil.slashblade.capability.slashblade.*;
import mods.flammpfeil.slashblade.client.renderer.CarryType;
import mods.flammpfeil.slashblade.registry.SlashBladeItems;
import mods.flammpfeil.slashblade.util.AttackManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.scex.slashbladelegacy.*;

/** 重锋改变接口时不报错、只会静默失效的兼容点：旧构造函数、范围攻击入口、左键连招。 */
final class UpstreamApiContracts {
    static void run(ServerPlayer player,Map<String,Object> report) {
        var rows=new LinkedHashMap<String,Object>();report.put("upstream_api",rows);
        rows.put("blade_state_constructors",constructors());
        rows.put("area_attack",areaAttack(player));
        rows.put("left_click_combo",leftClick(player));
    }

    /** 附属按旧版重锋编译时直接调用当时的规范构造函数。 */
    private static List<Integer> constructors() {
        var id=ResourceLocation.parse("slashblade:standby");var art=ResourceLocation.parse("slashblade:drive_vertical");
        var texture=Optional.of(ResourceLocation.parse("slashblade:texture"));var model=Optional.of(ResourceLocation.parse("slashblade:model"));
        var head=List.<Object>of("item.test.blade",7f,11,12,13,false,true,art,true);
        var tail=List.<Object>of(id,CarryType.PSO2,0x123456,true,new Vec3(1,2,3),texture,model,List.of(art));
        var first=new ArrayList<Object>(head);first.addAll(tail); // 2.0.x：17 项
        var second=new ArrayList<Object>(head);second.add(Optional.of(List.of()));second.add(true);second.addAll(tail); // 2.1.x–2.2.1：19 项
        var counts=new ArrayList<Integer>();
        for(var arguments:List.of(first,second)) {
            var match=Arrays.stream(BladeStateData.class.getConstructors()).filter(c->c.getParameterCount()==arguments.size()).toList();
            check(match.size()==1,"old "+arguments.size()+"-argument BladeStateData constructor is callable");
            BladeStateData data;
            try {data=(BladeStateData)match.getFirst().newInstance(arguments.toArray());}
            catch(ReflectiveOperationException failure) {throw new AssertionError("Upstream API: old constructor "+arguments.size(),failure);}
            check(data.translationKey().equals("item.test.blade") && data.baseAttackModifier()==7 && data.proudSoul()==11 && data.killCount()==12 && data.refine()==13
                    && !data.broken() && data.sealed() && data.slashArtsKey().equals(art) && data.defaultBewitched() && data.comboRoot().equals(id)
                    && data.carryType()==CarryType.PSO2 && data.effectColor()==0x123456 && data.effectColorInverse() && data.adjust().equals(new Vec3(1,2,3))
                    && data.texture().equals(texture) && data.model().equals(model) && data.specialEffects().equals(List.of(art)),"old constructor keeps every argument in place "+arguments.size());
            boolean complete=arguments.size()==19;
            check(data.defaultSwordTypes().isPresent()==complete && data.destructable()==complete && data.firstPersonOffset().equals(Vec3.ZERO),"fields unknown to the caller use codec defaults "+arguments.size());
            counts.add(arguments.size());
        }
        return counts;
    }

    private static Map<String,Object> areaAttack(ServerPlayer player) {
        var held=player.getMainHandItem();var position=player.position();var blade=new ItemStack(SlashBladeItems.SLASHBLADE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND,blade);player.setPos(8,160,8);player.setYRot(0);player.setXRot(0);player.setOnGround(true);player.fallDistance=0;player.setSprinting(false);player.removeAllEffects();
        BladeStateAccess.of(blade).orElseThrow().setComboSeq(ResourceLocation.parse("slashblade:judgement_cut"));
        var target=EntityType.ZOMBIE.create(player.level());target.setNoAi(true);target.setNoGravity(true);target.getAttribute(Attributes.ARMOR).setBaseValue(0);target.setPos(8,160,10);
        var seen=new ArrayList<DamageSource>();Consumer<LivingIncomingDamageEvent> observe=e->{if(e.getEntity()==target)seen.add(e.getSource());};
        try {
            player.level().addFreshEntity(target);NeoForge.EVENT_BUS.addListener(observe);check(LegacyMode.legacy(player),"legacy player fixture");
            float direct=hit(player,target,()->AttackManager.doMeleeAttack(player,target,true,true,2));
            float area=hit(player,target,()->AttackManager.areaAttack(player,e->{},2,true,true,true));
            check(direct==6,"direct SA melee uses legacy damage: "+direct);
            check(area==direct,"area SA melee uses the same legacy damage: "+area+" / "+direct);
            // 附属明确指定伤害来源时，按附属的来源结算，不改写成旧版普通攻击。
            var source=player.damageSources().indirectMagic(player,player);seen.clear();
            hit(player,target,()->AttackManager.areaAttack(player,e->{},2,true,true,true,(List<Entity>)null,source));
            check(seen.size()==1 && seen.getFirst()==source,"explicit damage source is preserved");
            return Map.of("direct",direct,"area",area,"explicit_source",true);
        } finally {NeoForge.EVENT_BUS.unregister(observe);target.discard();player.setItemInHand(InteractionHand.MAIN_HAND,held);player.setPos(position);}
    }
    private static float hit(ServerPlayer player,net.minecraft.world.entity.LivingEntity target,Runnable attack) {
        target.setHealth(20);target.invulnerableTime=0;target.setDeltaMovement(Vec3.ZERO);target.setPos(8,160,10);LegacyDamage.update(player);attack.run();return 20-target.getHealth();
    }

    /** 旧模式由旧版连段接管左键；若仍接受上游的左键连招，客户端会取消普通攻击，左键便打不中目标。 */
    private static boolean leftClick(ServerPlayer player) {
        var held=player.getMainHandItem();var blade=new ItemStack(SlashBladeItems.SLASHBLADE.get());player.setItemInHand(InteractionHand.MAIN_HAND,blade);
        var data=player.getPersistentData();boolean modern=data.getBoolean(LegacyMode.MODERN);
        try {
            var state=BladeStateAccess.of(blade).orElseThrow();state.setBroken(false);state.setSealed(false);state.setComboRoot(Contracts.LEFT_CLICK_COMBO.getId());
            data.putBoolean(LegacyMode.MODERN,true);check(state.acceptsLeftClickCombo(player),"modern player keeps upstream left-click combos");
            data.putBoolean(LegacyMode.MODERN,false);check(!state.acceptsLeftClickCombo(player),"legacy player keeps the old left-click hit");
            return true;
        } finally {data.putBoolean(LegacyMode.MODERN,modern);player.setItemInHand(InteractionHand.MAIN_HAND,held);}
    }
    private static void check(boolean value,String message) {if(!value)throw new AssertionError("Upstream API: "+message);}
}

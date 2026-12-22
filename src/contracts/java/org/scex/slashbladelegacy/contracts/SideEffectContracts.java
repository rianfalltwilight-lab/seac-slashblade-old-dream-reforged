package org.scex.slashbladelegacy.contracts;

import com.mojang.authlib.GameProfile;
import java.util.*;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.item.SwordType;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.registry.SlashBladeItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import org.scex.slashbladelegacy.*;

/** 动作本身正确、但附带后果有误的情形：精防恢复药水、弹开弹射物、收刀嘲讽、切换检查。 */
final class SideEffectContracts {
    private static final List<String> failures=new ArrayList<>();
    static void run(MinecraftServer server,Map<String,Object> report) {
        failures.clear();var rows=new LinkedHashMap<String,Object>();report.put("side_effects",rows);
        guardKeepsHealth(server);reflection(server);taunt(server);settledSwords(server);rows.put("burst_drive",burstDrive(server));
        rows.put("failures",List.copyOf(failures));
        if(!failures.isEmpty())throw new AssertionError("Side effects: "+failures);
    }
    private static ServerPlayer player(MinecraftServer server) {
        var p=net.neoforged.neoforge.common.util.FakePlayerFactory.get(server.overworld(),new GameProfile(UUID.randomUUID(),"SideEffect"));
        p.setPos(24,160,-8);p.setYRot(0);p.setXRot(0);p.setOnGround(true);server.overworld().addNewPlayer(p);
        var blade=new ItemStack(SlashBladeItems.SLASHBLADE.get());blade.enchant(p.registryAccess().holderOrThrow(Enchantments.POWER),1);
        var state=BladeStateAccess.of(blade).orElseThrow();state.setDefaultBewitched(true);state.setBroken(false);state.setSealed(false);state.setProudSoulCount(1000);
        p.setItemInHand(InteractionHand.MAIN_HAND,blade);LegacyMode.bindInventory(p);
        if(!SwordType.from(blade).contains(SwordType.BEWITCHED))throw new IllegalStateException("fixture blade is not bewitched");
        return p;
    }
    private static void guardKeepsHealth(MinecraftServer server) {
        var p=player(server);var enemy=EntityType.ZOMBIE.create(p.level());enemy.setNoAi(true);enemy.setPos(24,160,30);
        try {
            p.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST,600,4));p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,600,1));
            p.setHealth(40);p.setAbsorptionAmount(1);p.invulnerableTime=0;
            LegacyJustGuard.begin(p,p.getMainHandItem());p.startUsingItem(InteractionHand.MAIN_HAND);
            var event=new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p,new net.neoforged.neoforge.common.damagesource.DamageContainer(p.damageSources().mobAttack(enemy),4));
            LegacyJustGuard.incoming(event);check(event.isCanceled(),"guard fixture accepted");
            p.addEffect(new MobEffectInstance(MobEffects.POISON,100,0)); // 冻结期间获得的减益仍须移除
            p.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST,600,6)); // 冻结期间被改动的效果须还原
            for(int i=0;i<6;i++){InputClock.next(p);LegacyJustGuard.tick(p);}
            check(!p.hasEffect(MobEffects.POISON),"debuff gained during the freeze is removed");
            check(p.getEffect(MobEffects.HEALTH_BOOST)!=null && p.getEffect(MobEffects.HEALTH_BOOST).getAmplifier()==4,"changed effect returns to its snapshot");
        } finally {p.discard();enemy.discard();}
        p=player(server);enemy=EntityType.ZOMBIE.create(p.level());enemy.setNoAi(true);enemy.setPos(24,160,30);
        try {
            p.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST,600,4));p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,600,1));
            p.setHealth(40);p.setAbsorptionAmount(1);p.invulnerableTime=0;
            LegacyJustGuard.begin(p,p.getMainHandItem());p.startUsingItem(InteractionHand.MAIN_HAND);
            LegacyJustGuard.incoming(new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p,new net.neoforged.neoforge.common.damagesource.DamageContainer(p.damageSources().mobAttack(enemy),4)));
            for(int i=0;i<6;i++){InputClock.next(p);LegacyJustGuard.tick(p);}
            check(p.getHealth()==40,"guard must not cost Health Boost hearts: "+p.getHealth()+" / 40");
            check(p.getAbsorptionAmount()==1,"guard must not refill absorption: "+p.getAbsorptionAmount()+" / 1");
        } finally {p.discard();enemy.discard();}
    }
    private static void reflection(MinecraftServer server) {
        var p=player(server);var level=p.serverLevel();var drowned=EntityType.DROWNED.create(level);drowned.setNoAi(true);drowned.setPos(24,160,12);
        var shulker=EntityType.SHULKER.create(level);shulker.setNoAi(true);shulker.setPos(30,160,8);
        var spawned=new ArrayList<Entity>(List.of(drowned,shulker));
        try {
            level.addFreshEntity(drowned);level.addFreshEntity(shulker);
            var trident=new net.minecraft.world.entity.projectile.ThrownTrident(level,drowned,new ItemStack(Items.TRIDENT));trident.setPos(24,161,-6);trident.pickup=AbstractArrow.Pickup.DISALLOWED;level.addFreshEntity(trident);spawned.add(trident);
            var bullet=new ShulkerBullet(level,shulker,p,net.minecraft.core.Direction.Axis.X);bullet.setPos(24,161,-6);level.addFreshEntity(bullet);spawned.add(bullet);
            LegacyProjectileGuard.intercept(p,p.getMainHandItem(),p.getBoundingBox().inflate(4),true,true);
            check(trident.getOwner()==p && !trident.isRemoved(),"trident is still reflected");
            check(trident.pickup==AbstractArrow.Pickup.DISALLOWED,"reflecting a drowned's trident must not make it collectable");
            check(bullet.isRemoved(),"a homing shulker bullet is destroyed instead of being turned into an untouchable one");
        } finally {spawned.forEach(Entity::discard);p.discard();}
    }
    private static void taunt(MinecraftServer server) {
        var p=player(server);var level=p.serverLevel();
        var golem=EntityType.IRON_GOLEM.create(level);golem.setPlayerCreated(true);var snow=EntityType.SNOW_GOLEM.create(level);var zombie=EntityType.ZOMBIE.create(level);
        var all=List.of(golem,snow,zombie);boolean friendly=LegacyCompat.FRIENDLY_TARGETS.get();
        try {
            for(int i=0;i<3;i++){var mob=all.get(i);mob.setNoAi(true);mob.setPos(22+2*i,160,-4);level.addFreshEntity(mob);}
            LegacyTaunt.fire(p,p.getMainHandItem());
            check(zombie.getTarget()==p,"hostile mob is still taunted");
            check(golem.getTarget()==null && snow.getTarget()==null,"default rules leave golems alone");
            golem.setLastHurtByMob(p);LegacyTaunt.fire(p,p.getMainHandItem());
            check(golem.getTarget()==null,"a golem the player hit by accident is not taunted");
            golem.setLastHurtByMob(null);LegacyCompat.FRIENDLY_TARGETS.set(true);LegacyTaunt.fire(p,p.getMainHandItem());
            check(golem.getTarget()==null && snow.getTarget()==null,"golems stay exempt when friendly targets are enabled");
        } finally {LegacyCompat.FRIENDLY_TARGETS.set(friendly);all.forEach(Entity::discard);p.discard();}
    }
    /** 已插住、只剩倒计时的旧版剑不需要等待；仅仅检查能否切换时不得移除任何剑。 */
    private static void settledSwords(MinecraftServer server) {
        for(String kind:List.of("summoned blade","upthrust marker","phantom sword")) {
            var p=player(server);var level=p.serverLevel();var target=EntityType.ZOMBIE.create(level);target.setNoAi(true);target.setPos(24,160,-5);level.addFreshEntity(target);
            Entity sword=null;
            try {
                var source=LegacyRangeAttack.sourceId(p.getMainHandItem());
                if(kind.equals("upthrust marker")) {
                    p.getMainHandItem().enchant(p.registryAccess().holderOrThrow(Enchantments.PUNCH),1);LegacyUpthrust.attach(p,target);
                    sword=level.getEntitiesOfClass(LegacyUpthrust.class,target.getBoundingBox().inflate(4)).stream().findFirst().orElseThrow();
                } else {
                    var tag=new CompoundTag();
                    if(kind.equals("summoned blade")){var blade=new LegacySummonedBlade(SummonedBladeMode.BLADE.get(),level);blade.initialize(p,1,0x3333FF,source,null);sword=blade;blade.saveWithoutId(tag);}
                    else {var phantom=new LegacyPhantomSword(SummonedBladeMode.SWORD.get(),level);phantom.initialize(p,source,LegacyRangeAttack.Art.SINGLE,0,1,0x3333FF,null,null,false);sword=phantom;phantom.saveWithoutId(tag);tag.putInt("LegacyAge",12);}
                    tag.putUUID("LegacyAttached",target.getUUID());sword.load(tag);sword.setPos(24,161,-5);level.addFreshEntity(sword);
                }
                check(LegacyMode.ready(p),"stuck "+kind+" does not delay the switch");
                check(!sword.isRemoved(),"checking readiness keeps the "+kind);
                LegacyMode.request(p);check(!LegacyMode.pending(p) && LegacyMode.modern(p),"switch completes with a stuck "+kind);
                check(sword.isRemoved(),"completed switch retires the "+kind);
            } finally {if(sword!=null)sword.discard();target.discard();p.discard();}
        }
    }
    /** 幻影刃特效：伤害随评级和精炼变化，并保留本次斩击的倍率。装有日系附属时再走一遍真实事件。 */
    private static Map<String,Object> burstDrive(MinecraftServer server) {
        var p=player(server);var blade=p.getMainHandItem();var state=BladeStateAccess.of(blade).orElseThrow();var result=new LinkedHashMap<String,Object>();
        var rank=p.getData(mods.flammpfeil.slashblade.capability.concentrationrank.CapabilityConcentrationRank.RANK_POINT);
        try {
            p.experienceLevel=30;state.setBaseAttackModifier(7);state.setRefine(20);
            for(boolean high:new boolean[]{false,true}) {
                rank.setRawRankPoint(high?rank.getMaxCapacity():0);rank.setLastUpdte(p.level().getGameTime());LegacyDamage.update(p);
                for(double ratio:new double[]{1,.44}) {
                    var event=new mods.flammpfeil.slashblade.event.SlashBladeEvent.DoSlashEvent(blade,state,p,0,false,ratio,mods.flammpfeil.slashblade.util.KnockBacks.cancel);
                    var drive=LegacyNamedBlades.burstDrive(p,event);result.put((high?"high":"low")+"_rank_"+ratio,drive.getDamage());
                    check(Math.abs(drive.getDamage()-Math.max(1,LegacyArts.driveDamage(p,blade)*(float)ratio))<.001,"burst drive follows blade damage and slash ratio");drive.discard();
                }
            }
            check((double)result.get("low_rank_1.0")==7,"burst drive uses the blade's base attack: "+result);
            check((double)result.get("high_rank_1.0")>20,"rank and refine raise burst drive damage: "+result);
            if(net.neoforged.fml.ModList.get().isLoaded("slashblade_addon")) {
                state.addSpecialEffect(LegacyNamedBlades.BURST_DRIVE);
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new mods.flammpfeil.slashblade.event.SlashBladeEvent.DoSlashEvent(blade,state,p,0,false,1,mods.flammpfeil.slashblade.util.KnockBacks.cancel));
                var drives=p.level().getEntitiesOfClass(LegacyDrive.class,p.getBoundingBox().inflate(4),d->!d.isRemoved() && d.getOwner()==p);
                check(drives.size()==1 && drives.getFirst().getDamage()==(double)result.get("high_rank_1.0"),"real SJAP event uses the same damage");
                drives.forEach(Entity::discard);result.put("real_sjap_event",true);
            }
        } finally {p.discard();}
        return result;
    }
    private static void check(boolean value,String message) {if(!value)failures.add(message);}
}

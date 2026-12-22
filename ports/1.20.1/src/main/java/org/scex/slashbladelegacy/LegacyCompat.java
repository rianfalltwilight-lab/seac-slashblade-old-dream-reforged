package org.scex.slashbladelegacy;

import org.scex.slashbladelegacy.BladeStateAccess;
import mods.flammpfeil.slashblade.event.SlashBladeEvent;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.item.ReachModifier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ItemAttributeModifierEvent;

/** 注册兼容功能，修正攻击与触及距离。 */
@Mod(LegacyCompat.MOD_ID)
public final class LegacyCompat {
    public static final String MOD_ID = "slashblade_legacy_compat";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);
    /** 实测过的最新重锋版本。发版前随 VALIDATION.md 更新。 */
    private static final String TESTED_RESHARPED = "1.9.68";
    /** 尚未自己选过模式的玩家使用的模式。 */
    public enum CombatMode { LEGACY, MODERN }
    private static final java.util.UUID REACH = java.util.UUID.fromString("2D988C13-595B-4E58-B254-39BB6FA077FE");
    private static final java.util.UUID ATTACK = java.util.UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue BROKEN_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue BROKEN_REACH;
    public static final ForgeConfigSpec.BooleanValue SUMMONED_BLADE;
    public static final ForgeConfigSpec.BooleanValue LEGACY_CHARGE;
    public static final ForgeConfigSpec.BooleanValue GAIA_TARGETING;
    public static final ForgeConfigSpec.BooleanValue HOSTILE_TARGETING;
    public static final ForgeConfigSpec.BooleanValue LEGACY_COMBAT;
    public static final ForgeConfigSpec.EnumValue<CombatMode> DEFAULT_MODE;
    public static final ForgeConfigSpec.BooleanValue SHEATHING_REPAIR;
    public static final ForgeConfigSpec.BooleanValue LEGACY_RANK;
    public static final ForgeConfigSpec.BooleanValue LEGACY_TAUNT;
    public static final ForgeConfigSpec.BooleanValue SUPER_RESPECT_UNBREAKABLE;
    public static final ForgeConfigSpec.BooleanValue FRIENDLY_TARGETS;
    public static final ForgeConfigSpec.BooleanValue SOUL_FEEDING;
    private static final ForgeConfigSpec.ConfigValue<java.util.List<? extends String>> TAUNT_IGNORED;
    static {
        var builder = new ForgeConfigSpec.Builder();
        LEGACY_COMBAT = builder.comment("旧版系统总开关：连段、近战、剑技和幻影剑使用 1.7.10 r87 的规则。关闭后不能按键切换模式。",
                "Master switch for the legacy system: 1.7.10 r87 combos, melee, slash arts and phantom swords. Turning it off also disables the mode key.").define("restoreLegacyCombat", true);
        DEFAULT_MODE = builder.comment("从未自己切换过模式的玩家使用哪种模式：LEGACY 为旧版，MODERN 为重锋。玩家登录时生效，不改变已经选过的玩家。",
                "Mode for players who never chose one: LEGACY or MODERN (Resharped). Applied at login; players who already chose keep their mode.").defineEnum("defaultCombatMode", CombatMode.LEGACY);
        SUMMONED_BLADE = builder.comment("启用旧版 SB 幻影飞刀，以及在刀挂台上用耀魂宝珠切换 SB。",
                "Enable the legacy SB summoned blade and its toggle with a proudsoul sphere on a blade stand.").define("restoreSummonedBlade", true);
        LEGACY_CHARGE = builder.comment("旧版蓄力节奏：第 15 刻提示，第 16 至 18 刻松开为精准释放，第 19 刻起为普通释放。不改变重锋的连段。",
                "Legacy charge timing: cue at tick 15, release at 16-18 is just, 19+ is normal. Does not replace the modern combo graph.").define("restoreLegacyChargeWindow", true);
        SHEATHING_REPAIR = builder.comment("击杀经验修刀推迟到旧版收刀成功时结算，刀需要有 1000 耀魂。不额外奖励耀魂。",
                "Settle the kill XP repair when a legacy sheathing succeeds; the blade needs 1000 proud souls. No extra souls are awarded.").define("restoreSheathingRepair", true);
        LEGACY_RANK = builder.comment("恢复旧版评级的得分方式和重复招式递减。评级界面与同步仍用重锋的。",
                "Restore legacy rank awards and the penalty for repeated moves. The rank HUD and networking stay native.").define("restoreLegacyRank", true);
        LEGACY_TAUNT = builder.comment("原地完成收刀时嘲讽附近看得见的敌对生物（水平 10 格、垂直 5 格），使其获得 30 秒力量 II、速度 II 和抗性提升 I。",
                "A completed stationary sheathing taunts visible hostile mobs within 10 blocks (5 vertically) and gives them Strength II, Speed II and Resistance I for 30 seconds.").define("restoreLegacyTaunt", true);
        BROKEN_DAMAGE = builder.comment("断刀保留旧版的 +2 伤害修正。不会修复刀。",
                "Keep the legacy +2 damage modifier on broken blades. Does not repair the blade.").define("restoreBrokenDamage", true);
        BROKEN_REACH = builder.comment("断刀使用与完好的刀相同的攻击距离。不影响方块触及距离和完好的刀。",
                "Give broken blades the normal blade reach. Does not change block reach or intact blades.").define("restoreBrokenReach", true);
        GAIA_TARGETING = builder.comment("可以直接选中植物魔法的盖亚守护者，不需要先交手。不改变盖亚的受伤规则。",
                "Allow targeting the Botania Gaia Guardian without a prior hit. Does not change Gaia damage rules.").define("fixGaiaTargeting", true);
        HOSTILE_TARGETING = builder.comment("范围攻击选敌时保留对攻击者的判断，并接受实体标签 slashblade_legacy_compat:additional_hostile_targets。不会自动攻击所有怪物类实体。",
                "Keep attacker-aware filtering in area attacks and accept the entity tag slashblade_legacy_compat:additional_hostile_targets. Does not attack every MONSTER entity.").define("fixHostileTargeting", true);
        SUPER_RESPECT_UNBREAKABLE=builder.comment("旧版超级剑技是否尊重“无法破坏”：true 不扣这类刀的耐久；false 严格按 r87 强制设为半耐久。",
                "Honor the Unbreakable tag for legacy Super SA. Disable for strict r87 half-durability payment.").define("superArtsRespectUnbreakable",true);
        FRIENDLY_TARGETS=builder.comment("旧版右键范围攻击和剑技是否选中友好生物。已驯服的宠物、盟友和坐骑始终受保护；主动攻击你的生物始终可以反击。",
                "Allow friendly targets in legacy area attacks and arts. Independent of Resharped friendlyEnable; PvP remains separate.").define("attackFriendlyEntities",false);
        SOUL_FEEDING=builder.comment("允许手持普通耀魂材料左键刀挂台，给刀增加耀魂。潜行左键总是喂入；普通左键优先执行点火、附魔、切换 SB 和特效操作。",
                "Consume one plain soul per feed, even in creative; tiny/fragment/ingot/sphere/crystal/trapezohedron grant 100/200/400/400/500/500 souls.").define("enableDirectSoulFeeding",true);
        TAUNT_IGNORED=builder.comment("收刀嘲讽永远不会激怒的实体 ID。默认包含铁傀儡和雪傀儡，即使玩家误伤过它们。",
                "Entity IDs which the sheathing taunt never provokes, even after the player hit them.").defineListAllowEmpty(java.util.List.of("tauntIgnoredEntities"),
                ()->java.util.List.of("minecraft:iron_golem","minecraft:snow_golem"),
                value->value instanceof String id && ResourceLocation.tryParse(id)!=null);
        SPEC = builder.build();
    }
    /** 离开世界后仍可能触发物品或搜索回调。此时 SERVER 配置已卸载。 */
    public static boolean isEnabled(ForgeConfigSpec.BooleanValue option) {
        if (!SPEC.isLoaded()) return false;
        try {
            return option.get();
        } catch (IllegalStateException unavailable) {
            // 配置可能在客户端回调期间卸载。配置仍加载时继续抛出错误。
            if (!SPEC.isLoaded()) return false;
            throw unavailable;
        }
    }
    /** 未选过模式的玩家是否使用重锋模式。 */
    static boolean defaultModern() { return SPEC.isLoaded() && DEFAULT_MODE.get() == CombatMode.MODERN; }
    /** 该重锋版本是否比实测过的更新。版本串可能带游戏版本后缀，例如 2.2.3-1.21.1。 */
    public static boolean newerThanTested(String version) {
        int suffix = version.indexOf('-');
        return new org.apache.maven.artifact.versioning.DefaultArtifactVersion(suffix < 0 ? version : version.substring(0, suffix))
                .compareTo(new org.apache.maven.artifact.versioning.DefaultArtifactVersion(TESTED_RESHARPED)) > 0;
    }
    /** 重锋更新常使旧版功能悄悄失效。只在日志里提醒，不阻止启动。 */
    private static void warnUntested(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event) {
        net.minecraftforge.fml.ModList.get().getModContainerById("slashblade").map(mod -> mod.getModInfo().getVersion().toString())
                .filter(LegacyCompat::newerThanTested).ifPresent(version -> LOGGER.warn(
                        "SlashBlade: Resharped {} is newer than {}, the newest version this build was tested with. If legacy combos, damage or blade rendering misbehave, include both versions in your report.",
                        version, TESTED_RESHARPED));
    }
    /** 收刀嘲讽是否排除该实体类型。 */
    public static boolean tauntIgnores(net.minecraft.world.entity.EntityType<?> type) {
        if (!SPEC.isLoaded()) return false;
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type);
        for (var value : TAUNT_IGNORED.get()) if (id.equals(ResourceLocation.tryParse(value))) return true;
        return false;
    }
    public LegacyCompat() {
        var modBus = net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus();
        // SERVER 配置同步到客户端。修改后重启并重新装备物品。
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC);
        LegacyNetwork.register();
        modBus.addListener(LegacyCompat::warnUntested);
        MinecraftForge.EVENT_BUS.addListener(LegacyModeCommand::register);
        LegacyMode.register();
        BladeEvents.register();
        if(!BladeEvents.UPDATE_ATTACK)MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,LegacyCompat::oldAttackAttributes);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, LegacyCompat::reach);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LegacyCompat::validateMelee);
        SummonedBladeMode.ENTITIES.register(modBus);
        LegacyArts.initialize();
        LegacyNamedBlades.initialize();
        LegacyCombat.COMBOS.register(modBus);
        LegacyArts.ARTS.register(modBus);
        LegacyNamedBlades.ARTS.register(modBus);
        LegacyNamedBlades.EFFECTS.register(modBus);
        MinecraftForge.EVENT_BUS.addListener(LegacyCombat::tick);
        MinecraftForge.EVENT_BUS.addListener(LegacyAirControl::tick);
        MinecraftForge.EVENT_BUS.addListener(LegacyLockOn::tick);
        MinecraftForge.EVENT_BUS.addListener(LegacyFireResistance::tick);
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) -> {LegacyJustGuard.clear(event.getEntity());LegacyRangeAttack.clear(event.getEntity());});
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) -> LegacyRank.synchronize(event.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) -> LegacyRank.synchronize(event.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent event) -> LegacyRank.synchronize(event.getEntity()));
        MinecraftForge.EVENT_BUS.addListener(LegacyFreeze::tick);
        MinecraftForge.EVENT_BUS.addListener(LegacyArtEntity::teleport);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, LegacyTaunt::experience);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SummonedBladeMode::interact);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LegacySoulFeeding::sneaking);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SummonedBladeMode::attackStand);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, LegacyBladeSouls::stand);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, LegacyEnchantments::stand);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, LegacySoulFeeding::fallback);
        BladeInput.listen(EventPriority.HIGH, SummonedBladeMode::input);
        MinecraftForge.EVENT_BUS.addListener(SummonedBladeMode::tooltip);
        MinecraftForge.EVENT_BUS.addListener(LegacyDamageTooltip::tooltip);
        MinecraftForge.EVENT_BUS.addListener(LegacyBladeStandInteraction::block);
        MinecraftForge.EVENT_BUS.addListener(LegacyBladeStandInteraction::entity);
        MinecraftForge.EVENT_BUS.addListener(LegacyManaBridge::playerTick);
        MinecraftForge.EVENT_BUS.addListener(LegacyZephyr::use);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,LegacyZephyr::hit);
    }
    private static void validateMelee(net.minecraftforge.event.entity.player.AttackEntityEvent event) {
        var player = event.getEntity();
        // 重锋模式使用原生范围判定，允许命中方块后的目标。
        if(!LegacyMode.legacy(player))return;
        var stack = player.getMainHandItem();
        // AttackManager 在结算连段伤害时设置此标记。
        if (!(stack.getItem() instanceof ItemSlashBlade)
                || !BladeStateAccess.of(stack).map(s -> s.onClick()).orElse(false)) return;
        var target = event.getTarget();
        // 当前伤害上下文匹配目标和范围时，使用旧版区域规则。
        if (LegacyDamage.scoped(player, target, stack)) return;
        double reach = mods.flammpfeil.slashblade.util.TargetSelector.getResolvedReach(player);
        if (!Double.isFinite(reach) || reach <= 0 || !player.hasLineOfSight(target)
                || BladeApi.targetDistanceSqr(target,player) >= reach*reach)
            event.setCanceled(true);
    }
    static double damage(net.minecraft.world.item.ItemStack blade,mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState state,double origin,double current) {
        if(LegacyMode.legacy(blade))return state.isBroken() || state.isSealed()?2:state.getBaseAttackModifier()+state.getAttackAmplifier();
        if(LegacyMode.enabled(blade,BROKEN_DAMAGE) && blade.getItem() instanceof ItemSlashBlade && state.isBroken()
                && Double.compare(origin,-1.5)==0 && Double.compare(current,origin)==0)return 2;
        return current;
    }
    private static void oldAttackAttributes(ItemAttributeModifierEvent event) {
        var blade=event.getItemStack();
        if(event.getSlotType()!=EquipmentSlot.MAINHAND || !(blade.getItem() instanceof ItemSlashBlade)
                || blade.hasTag() && blade.getTag().contains("AttributeModifiers",9))return;
        var state=BladeStateAccess.of(blade).orElse(null);if(state==null)return;
        var modifier=event.getModifiers().get(Attributes.ATTACK_DAMAGE).stream().filter(value->value.getId().equals(ATTACK)
                && value.getOperation()==AttributeModifier.Operation.ADDITION).findFirst().orElse(null);
        if(modifier==null)return;
        double amount=damage(blade,state,modifier.getAmount(),modifier.getAmount());
        // The old native formula has no final subtraction of one.
        if(state.isBroken() && LegacyMode.enabled(blade,BROKEN_DAMAGE) && Double.compare(modifier.getAmount(),-.5)==0)amount=2;
        if(Double.compare(amount,modifier.getAmount())!=0){
            event.removeModifier(Attributes.ATTACK_DAMAGE,modifier);
            event.addModifier(Attributes.ATTACK_DAMAGE,new AttributeModifier(ATTACK,modifier.getName(),amount,modifier.getOperation()));
        }
    }
    private static void reach(ItemAttributeModifierEvent event) {
        var stack = event.getItemStack();
        if (event.getSlotType() != EquipmentSlot.MAINHAND
                || !LegacyMode.enabled(stack, BROKEN_REACH) || !(stack.getItem() instanceof ItemSlashBlade)
                || stack.hasTag() && stack.getTag().contains("AttributeModifiers", 9)
                || !BladeStateAccess.of(stack).map(state -> state.isBroken()).orElse(false)) return;
        var attribute = net.minecraftforge.common.ForgeMod.ENTITY_REACH.get();
        var original = event.getModifiers().get(attribute).stream().filter(modifier ->
                modifier.getId().equals(REACH) && modifier.getOperation() == AttributeModifier.Operation.ADDITION
                && Double.compare(modifier.getAmount(), ReachModifier.BrokendReach()) == 0).findFirst();
        original.ifPresent(modifier -> {
            event.removeModifier(attribute, modifier);
            event.addModifier(attribute, new AttributeModifier(REACH, "Reach amplifier",
                    ReachModifier.BladeReach(), AttributeModifier.Operation.ADDITION));
        });
    }
}

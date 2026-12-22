package org.scex.slashbladelegacy;

import java.util.*;
import mods.flammpfeil.slashblade.capability.concentrationrank.CapabilityConcentrationRank;
import mods.flammpfeil.slashblade.capability.concentrationrank.IConcentrationRank;
import mods.flammpfeil.slashblade.capability.inputstate.CapabilityInputState;
import org.scex.slashbladelegacy.BladeStateAccess;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import mods.flammpfeil.slashblade.entity.IShootable;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.util.InputCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.network.PacketDistributor;

/** 服务端保存玩家模式。物品标记只提供模式信息，不表示所有权。 */
public final class LegacyMode {
    public static final String MODERN="slashblade_legacy_compat.modern_mode";
    private static final String EPOCH="slashblade_legacy_compat.mode_epoch",ACTION_OWNER="slashblade_legacy_compat.action_owner";
    /** 玩家是否自己选过模式（按键或管理员指定）；没选过的跟随服务器默认。HINTED 记录是否已提示过按键。 */
    private static final String CHOSEN="slashblade_legacy_compat.mode_chosen",HINTED="slashblade_legacy_compat.mode_hinted";
    private static final ThreadLocal<Boolean> CONTEXT=new ThreadLocal<>();
    private static final Map<UUID,Boolean> CLIENT=new HashMap<>(); // 只在客户端主线程访问。
    private static final class Pending {
        final boolean modern;String reason;long shown;
        Pending(boolean modern){this.modern=modern;}
    }
    /** 管理员指定模式的结果。 */
    public enum Change { DISABLED,UNCHANGED,DONE,WAITING }
    private static final Map<ServerPlayer,Pending> PENDING=new WeakHashMap<>();
    private static final Map<UUID,Set<Entity>> OWNED=new HashMap<>();
    private static final Set<Entity> UNCLAIMED=Collections.newSetFromMap(new IdentityHashMap<>());
    private static final EnumSet<InputCommand> HELD=EnumSet.of(InputCommand.M_DOWN,InputCommand.R_DOWN,InputCommand.L_DOWN,InputCommand.SPRINT);
    private LegacyMode(){}
    public interface RankMode { void legacy$modern(boolean modern); boolean legacy$modern(); }
    public static boolean modern(Entity entity) {
        if(!(entity instanceof Player player))return false;
        return player.level().isClientSide?CLIENT.getOrDefault(player.getUUID(),false):player.getPersistentData().getBoolean(MODERN);
    }
    public static boolean legacy(Entity entity){return enabled(entity,LegacyCompat.LEGACY_COMBAT);}
    public static boolean enabled(Entity entity,ForgeConfigSpec.BooleanValue option){return !modern(entity) && LegacyCompat.isEnabled(option);}
    public static boolean legacy(ItemStack blade){return enabled(blade,LegacyCompat.LEGACY_COMBAT);}
    public static boolean enabled(ItemStack blade,ForgeConfigSpec.BooleanValue option){
        Boolean context=CONTEXT.get();
        boolean modern=context!=null?context:blade.hasTag() && blade.getTag().contains(MODERN);
        return !modern && LegacyCompat.isEnabled(option);
    }
    public static boolean legacyRank(IConcentrationRank rank){
        return !(rank instanceof RankMode mode && mode.legacy$modern()) && LegacyCompat.isEnabled(LegacyCompat.LEGACY_COMBAT)
                && LegacyCompat.isEnabled(LegacyCompat.LEGACY_RANK);
    }
    public static Scope context(Entity user){return new Scope(modern(user));}
    public static final class Scope implements AutoCloseable {
        private final Boolean previous;
        private Scope(boolean modern){previous=CONTEXT.get();CONTEXT.set(modern);}
        @Override public void close(){if(previous==null)CONTEXT.remove();else CONTEXT.set(previous);}
    }
    public static void bindRank(Player player){
        var rank=LegacyCapabilities.rank(player);
        if(rank instanceof RankMode mode)mode.legacy$modern(modern(player));
    }
    public static void bind(ItemStack blade,Entity user){
        if(blade.isEmpty() || !(blade.getItem() instanceof ItemSlashBlade))return;
        boolean modern=modern(user);
        boolean marked=blade.hasTag() && blade.getTag().contains(MODERN);
        if(marked==modern){
            if(!modern && !user.level().isClientSide)LegacyNamedBlades.seed(blade);
            return;
        }
        var state=BladeStateAccess.of(blade).orElseThrow();
        if(modern)blade.getOrCreateTag().putBoolean(MODERN,true);else if(blade.hasTag())blade.getTag().remove(MODERN);
        // 模式变化时清除原用户的连段和蓄力。
        state.setComboSeq(ComboStateRegistry.NONE.getId());state.setLastActionTime(user.level().getGameTime());state.setOnClick(false);
        state.setAttackAmplifier(0);LegacyAdditionalAttack.clearCharged(blade);
        if(!modern && !user.level().isClientSide)LegacyNamedBlades.seed(blade,state);
    }
    public static void bindInventory(Player player){
        bindRank(player);
        for(int i=0;i<player.getInventory().getContainerSize();i++)bind(player.getInventory().getItem(i),player);
    }
    public static void receive(Player local,UUID id,boolean modern){
        CLIENT.put(id,modern);
        var player=local.level().getPlayerByUUID(id);if(player!=null){bindInventory(player);player.swinging=false;player.swingTime=0;player.attackAnim=0;player.oAttackAnim=0;}
    }
    public static void clearClient(){CLIENT.clear();}
    public static boolean pending(ServerPlayer player){return PENDING.containsKey(player);}
    public static void request(ServerPlayer player){
        if(!LegacyCompat.isEnabled(LegacyCompat.LEGACY_COMBAT)){message(player,"disabled");return;}
        if(PENDING.remove(player)!=null){message(player,"cancelled");return;}
        begin(player,!modern(player));
    }
    /** 管理员指定模式。与按键走同一等待流程，不打断进行中的动作。 */
    public static Change set(ServerPlayer player,boolean modern){
        if(!LegacyCompat.isEnabled(LegacyCompat.LEGACY_COMBAT))return Change.DISABLED;
        PENDING.remove(player);
        if(modern(player)==modern){player.getPersistentData().putBoolean(CHOSEN,true);return Change.UNCHANGED;}
        return begin(player,modern)?Change.DONE:Change.WAITING;
    }
    private static boolean begin(ServerPlayer player,boolean modern){
        PENDING.put(player,new Pending(modern));
        if(finish(player))return true;
        waiting(player);return false;
    }
    /** 说明正在等什么。快捷栏提示约 3 秒后消失，所以定期补发；原因变化时也不逐 tick 刷新。 */
    private static void waiting(ServerPlayer player){
        var pending=PENDING.get(player);if(pending==null)return;
        String reason=blocker(player);long now=player.level().getGameTime(),age=now-pending.shown;
        if(reason==null)reason=pending.reason==null?"combo":pending.reason;
        if(pending.reason!=null && age>=0 && age<(reason.equals(pending.reason)?40:5))return;
        pending.reason=reason;pending.shown=now;
        player.displayClientMessage(Component.translatable("slashblade_legacy_compat.mode.waiting",name(pending.modern),
                Component.translatable("slashblade_legacy_compat.mode.wait."+reason),Component.keybind(KEY)),true);
    }
    /** 模式的显示名。 */
    public static Component name(boolean modern){return Component.translatable("slashblade_legacy_compat.mode.name."+(modern?"modern":"legacy"));}
    private static final String KEY="key.slashblade_legacy_compat.toggle_mode";
    /** 没有自己选过模式的玩家使用服务器默认值。只在登录时应用，不会在战斗中途改变模式。 */
    static void applyDefault(ServerPlayer player){
        var data=player.getPersistentData();
        // 旧存档没有此标记：切换过（代次大于 0）即视为自己选过。
        if(!data.contains(CHOSEN))data.putBoolean(CHOSEN,data.getLong(EPOCH)>0);
        if(data.getBoolean(CHOSEN))return;
        boolean modern=LegacyCompat.defaultModern();
        if(modern!=data.getBoolean(MODERN)){data.putBoolean(MODERN,modern);data.putLong(EPOCH,data.getLong(EPOCH)+1);}
    }
    /** 每名玩家只提示一次切换按键；按键名按客户端实际绑定显示。 */
    static boolean hint(ServerPlayer player){
        var data=player.getPersistentData();
        if(data.getBoolean(HINTED) || !LegacyCompat.isEnabled(LegacyCompat.LEGACY_COMBAT))return false;
        data.putBoolean(HINTED,true);
        player.sendSystemMessage(Component.translatable("slashblade_legacy_compat.mode.hint",name(modern(player)),Component.keybind(KEY)));
        return true;
    }
    /** 玩家自身仍在进行的动作；没有时为 null。返回值对应 mode.wait.* 提示。 */
    private static String busy(ServerPlayer player){
        if(!player.isAlive())return "dead";
        if(player.containerMenu!=player.inventoryMenu)return "container";
        if(player.isUsingItem())return "using";
        var input=LegacyCapabilities.input(player);
        if(player.swinging || input.getCommands().stream().anyMatch(HELD::contains))return "input";
        var data=player.getPersistentData();long now=player.level().getGameTime();
        if(data.getInt("sb.avoid.counter")>0 || data.getInt("sb.avoid.trickup")>0 || data.getInt("sb.airtrick.counter")>0
                || data.contains("SB.AvoidTimeout") && now<=data.getLong("SB.AvoidTimeout")+1)return "move";
        return player.onGround()?null:"air";
    }
    public static boolean ready(ServerPlayer player){return blocker(player)==null;}
    /** 阻止切换的首个原因；可以切换时为 null。 */
    public static String blocker(ServerPlayer player){
        String busy=busy(player);if(busy!=null)return busy;
        for(var blade:List.of(player.getMainHandItem(),player.getOffhandItem())){
            var state=BladeStateAccess.of(blade).orElse(null);
            if(state!=null){var combo=BladeStateAccess.peek(state,player).getValue();if(!combo.equals(ComboStateRegistry.NONE.getId()) && !combo.equals(ComboStateRegistry.STANDBY.getId()))return "combo";}
        }
        // 只在等待切换时查询已登记的投射物。
        // 这里只判断，不移除实体：移除会触发离场事件，改动正在遍历的登记集合。
        var projectiles=OWNED.get(player.getUUID());
        if(projectiles!=null && projectiles.stream().anyMatch(e->blocks(e,player)) || UNCLAIMED.stream().anyMatch(e->blocks(e,player)))return "sword";
        return null;
    }
    private static boolean knownAction(Entity entity){
        String namespace=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace();
        return namespace.equals("slashblade") || namespace.equals(LegacyCompat.MOD_ID);
    }
    /**
     * 该动作在原地已无法推进：位于实体不 tick 的区块（模拟距离外、仅加载未 tick），或不在主人所在维度。
     * 不限命名空间：附属的召唤剑同样不能阻塞切换。
     */
    private static boolean stalled(Entity entity,Player player){
        if(entity.level()!=player.level())return true;
        // 乘客由载具 tick，按根载具所在位置判断。
        return entity.level() instanceof net.minecraft.server.level.ServerLevel level && !level.isPositionEntityTicking(entity.getRootVehicle().blockPosition());
    }
    private static final java.lang.reflect.Field IN_GROUND=inGround();
    private static java.lang.reflect.Field inGround(){
        try {
            var field=EntityAbstractSummonedSword.class.getDeclaredField("inGround");
            if(field.getType()==boolean.class && field.trySetAccessible())return field;
        } catch(NoSuchFieldException changed) {}
        LegacyCompat.LOGGER.warn("SlashBlade summoned swords no longer expose their ground state; mode switches wait for swords stuck in blocks");
        return null;
    }
    /** 重锋自己的召唤剑已插在目标或方块上，只剩消失倒计时。附属的子类可能另有收尾，不在此列。 */
    private static boolean stuckNative(Entity entity){
        if(!(entity instanceof EntityAbstractSummonedSword sword)
                || !net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace().equals("slashblade"))return false;
        if(sword.getHitEntity()!=null)return true;
        try {return IN_GROUND!=null && IN_GROUND.getBoolean(sword);}
        catch(IllegalAccessException impossible){throw new IllegalStateException(impossible);}
    }
    /** 动作已到寿命，或剑已插住、只剩倒计时。切换不必等待，完成时直接收尾。 */
    private static boolean settled(Entity entity){
        // 保留下一 tick 的正常到期边界。
        if(entity instanceof LegacyPhantomSword sword)return sword.stuckTarget()!=null || sword.age()+1>=Math.max(1,sword.lifetime());
        if(entity instanceof LegacySummonedBlade blade)return blade.stuckTarget()!=null;
        if(entity instanceof LegacyUpthrust)return true;
        if(entity instanceof LegacyArtEntity art)return art.age()+1>=Math.max(1,art.lifetime());
        if(entity instanceof LegacyDrive drive)return drive.age()+1>=Math.max(1,drive.getLifetime());
        return stuckNative(entity);
    }
    private static boolean blocks(Entity entity,Player player){
        return !entity.isRemoved() && owner(entity)==player && !settled(entity) && !stalled(entity,player);
    }
    /** 只收尾本模组与重锋已结束或停滞的动作；附属实体不按模式代次管理，只是不再阻塞切换。 */
    private static void retire(ServerPlayer player){
        var actions=new HashSet<Entity>(UNCLAIMED);var owned=OWNED.get(player.getUUID());if(owned!=null)actions.addAll(owned);
        for(var entity:actions)if(!entity.isRemoved() && owner(entity)==player && knownAction(entity) && (settled(entity) || stalled(entity,player))){
            // 重锋的剑按自己的方式碎裂，保留药水等收尾效果。
            if(stuckNative(entity) && !stalled(entity,player))((EntityAbstractSummonedSword)entity).burst();else entity.discard();
        }
    }
    private static void message(ServerPlayer player,String key){player.displayClientMessage(Component.translatable("slashblade_legacy_compat.mode."+key),true);}
    public static boolean finish(ServerPlayer player){
        if(!LegacyCompat.isEnabled(LegacyCompat.LEGACY_COMBAT)){if(PENDING.remove(player)!=null)message(player,"disabled");return false;}
        var next=PENDING.get(player);if(next==null || busy(player)!=null)return false;
        // 模式切换前，按原模式结算已完成的收刀。
        if(legacy(player)){
            // 副手没有主手物品 tick。此处结算两手已超时的连段。
            for(var blade:List.of(player.getMainHandItem(),player.getOffhandItem()))
                BladeStateAccess.of(blade).filter(s->timedOut(s,player)).ifPresent(s->s.resolvCurrentComboState(player));
            LegacySheathingRepair.tick(player);
        }
        // 附属可能在收刀回调中开始新动作。此时继续等待。
        if(!ready(player))return false;
        PENDING.remove(player);
        // 移除不再阻塞切换的旧动作，避免它们在新模式下继续。
        retire(player);
        clearTransient(player);
        player.getPersistentData().putBoolean(MODERN,next.modern);player.getPersistentData().putBoolean(CHOSEN,true);
        player.getPersistentData().putLong(EPOCH,player.getPersistentData().getLong(EPOCH)+1);bindInventory(player);
        for(var blade:List.of(player.getMainHandItem(),player.getOffhandItem()))BladeStateAccess.of(blade).ifPresent(s->{s.setComboSeq(ComboStateRegistry.NONE.getId());s.setOnClick(false);});
        player.swinging=false;player.swingTime=0;player.attackAnim=0;player.oAttackAnim=0;
        LegacyDamage.update(player);sync(player);player.inventoryMenu.broadcastChanges();
        var rank=LegacyCapabilities.rank(player);
        var rankMessage=new mods.flammpfeil.slashblade.network.RankSyncMessage();
        rankMessage.rawPoint=rank.getRankPoint(player.level().getGameTime());
        mods.flammpfeil.slashblade.network.NetworkManager.INSTANCE.send(PacketDistributor.PLAYER.with(()->player),rankMessage);
        message(player,next.modern?"modern":"legacy");return true;
    }
    private static boolean timedOut(mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState state,ServerPlayer player){
        var id=state.getComboSeq();
        if(id.equals(ComboStateRegistry.NONE.getId()) || id.equals(ComboStateRegistry.STANDBY.getId()))return false;
        var combo=ComboStateRegistry.REGISTRY.get().getValue(id);
        return combo!=null && state.getElapsedTime(player)*50L>=combo.getTimeoutMS();
    }
    private static void clearTransient(Player player){
        LegacyRangeAttack.clear(player);LegacySuperArts.clear(player);LegacyJustGuard.clear(player);LegacyCombat.clear(player);LegacySheathingRepair.clear(player);LegacyInputBudget.clear(player);SummonedBladeMode.clear(player);LegacyAirTrick.clear(player);
        var data=player.getPersistentData();
        // 退出事件可能发生在能力失效之后。
        player.getCapability(CapabilityInputState.INPUT_STATE).ifPresent(input->{
            var queue=((org.scex.slashbladelegacy.mixin.LegacySchedulerAccessor)input.getScheduler()).legacy$queue();
            for(String key:List.of("scex_legacy_range","SpiralSwords","StormSwords","BlisteringSwords","HeavyRainSwords","sendPartical","chargeSuperSA"))queue.remove(key);
        });
        for(String key:List.of("slashblade_legacy_compat.spiral","slashblade_legacy_compat.spiral_until","slashblade_legacy_compat.blistering_until","SB.AvoidTimeout","SB.AvoidComboTimeout","SB.AvoidCombo"))data.remove(key);
    }
    /** 重生后沿用选择记录与等待中的切换。 */
    private static void carry(Player original,Player next){
        var from=original.getPersistentData();
        for(String key:List.of(CHOSEN,HINTED))if(from.contains(key))next.getPersistentData().putBoolean(key,from.getBoolean(key));
        var pending=PENDING.remove(original);
        if(pending!=null && next instanceof ServerPlayer player)PENDING.put(player,pending);
    }
    private static void sync(ServerPlayer player){LegacyNetwork.sendToTrackingEntityAndSelf(player,new LegacyModePayload.State(player.getUUID(),modern(player)));}
    private static Entity owner(Entity entity){return entity instanceof IShootable s?s.getShooter():null;}
    private static boolean currentAction(Entity entity){
        String namespace=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace();
        if(!namespace.equals("slashblade") && !namespace.equals(LegacyCompat.MOD_ID))return true;
        var data=entity.getPersistentData();var shooter=owner(entity);
        Player player=shooter instanceof Player p?p:data.hasUUID(ACTION_OWNER)?entity.getServer().getPlayerList().getPlayer(data.getUUID(ACTION_OWNER)):null;
        if(player==null)return true;
        if(data.hasUUID(ACTION_OWNER) && data.getUUID(ACTION_OWNER).equals(player.getUUID()))
            return data.getLong(EPOCH)==player.getPersistentData().getLong(EPOCH);
        // 兼容尚未记录动作代次的旧存档。
        if(namespace.equals(LegacyCompat.MOD_ID) && modern(player))return false;
        data.putUUID(ACTION_OWNER,player.getUUID());data.putLong(EPOCH,player.getPersistentData().getLong(EPOCH));return true;
    }
    private static boolean track(Entity entity){
        if(!currentAction(entity)){entity.discard();return false;}
        var owner=owner(entity);if(owner instanceof Player)OWNED.computeIfAbsent(owner.getUUID(),ignored->Collections.newSetFromMap(new IdentityHashMap<>())).add(entity);
        else if(owner==null)UNCLAIMED.add(entity);
        return true;
    }
    public static void register(){
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent e)->{
            if(!modern(e.getEntity()))return;
            BladeStateAccess.of(e.getItemStack()).ifPresent(s->{
                var key=s.getSlashArtsKey();var art=LegacyArts.resolve(key);
                if(key!=null && key.getNamespace().equals(LegacyCompat.MOD_ID) && (art==LegacyArts.Art.WITHER || art==LegacyArts.Art.MAXIMUM || art==LegacyArts.Art.DIMENSION_SPIRAL))
                    e.getToolTip().add(Component.translatable("slashblade_legacy_compat.mode.fallback_sa"));
            });
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,(PlayerTickEvent e)->{if(e.phase==TickEvent.Phase.START && e.player.isAlive())bindInventory(e.player);});
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,(PlayerTickEvent e)->{if(e.phase==TickEvent.Phase.END && e.player instanceof ServerPlayer p && pending(p) && !finish(p))waiting(p);});
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,(PlayerEvent.PlayerLoggedInEvent e)->{
            if(e.getEntity() instanceof ServerPlayer p){applyDefault(p);bindInventory(p);sync(p);hint(p);for(var other:p.server.getPlayerList().getPlayers())if(other!=p)LegacyNetwork.sendToPlayer(p,new LegacyModePayload.State(other.getUUID(),modern(other)));}
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,(PlayerEvent.Clone e)->{e.getEntity().getPersistentData().putBoolean(MODERN,modern(e.getOriginal()));e.getEntity().getPersistentData().putLong(EPOCH,e.getOriginal().getPersistentData().getLong(EPOCH));carry(e.getOriginal(),e.getEntity());e.getOriginal().reviveCaps();try{clearTransient(e.getOriginal());}finally{e.getOriginal().invalidateCaps();}});
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,(PlayerEvent.PlayerRespawnEvent e)->{if(e.getEntity() instanceof ServerPlayer p){clearTransient(p);bindInventory(p);sync(p);}});
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGHEST,(PlayerEvent.PlayerChangedDimensionEvent e)->{if(e.getEntity() instanceof ServerPlayer p){clearTransient(p);bindInventory(p);sync(p);}});
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.StartTracking e)->{if(e.getEntity() instanceof ServerPlayer p && e.getTarget() instanceof Player other)LegacyNetwork.sendToPlayer(p,new LegacyModePayload.State(other.getUUID(),modern(other)));});
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e)->{PENDING.remove(e.getEntity());clearTransient(e.getEntity());});
        MinecraftForge.EVENT_BUS.addListener((EntityJoinLevelEvent e)->{if(!e.getLevel().isClientSide && e.getEntity() instanceof IShootable && !track(e.getEntity()))e.setCanceled(true);});
        MinecraftForge.EVENT_BUS.addListener((EntityLeaveLevelEvent e)->{
            if(e.getLevel().isClientSide || !(e.getEntity() instanceof IShootable))return;var entity=e.getEntity();UNCLAIMED.remove(entity);
            OWNED.values().forEach(set->set.remove(entity));OWNED.values().removeIf(Set::isEmpty);
        });
        MinecraftForge.EVENT_BUS.addListener((ServerTickEvent e)->{
            if(e.phase!=TickEvent.Phase.END || UNCLAIMED.isEmpty())return;
            var waiting=new ArrayList<>(UNCLAIMED);UNCLAIMED.clear();for(var entity:waiting)if(!entity.isRemoved()){
                if(owner(entity)!=null)track(entity);else if(entity.tickCount<5)UNCLAIMED.add(entity);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((LevelEvent.Unload e)->{if(!e.getLevel().isClientSide()){UNCLAIMED.removeIf(x->x.level()==e.getLevel());OWNED.values().forEach(s->s.removeIf(x->x.level()==e.getLevel()));OWNED.values().removeIf(Set::isEmpty);}});
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent e)->{PENDING.clear();OWNED.clear();UNCLAIMED.clear();});
    }
}

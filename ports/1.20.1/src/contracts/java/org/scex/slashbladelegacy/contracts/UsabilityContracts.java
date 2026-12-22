package org.scex.slashbladelegacy.contracts;

import com.mojang.authlib.GameProfile;
import java.util.*;
import mods.flammpfeil.slashblade.SlashBlade.RegistryEvents;
import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import mods.flammpfeil.slashblade.util.InputCommand;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.KeybindContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.scex.slashbladelegacy.*;

/** 玩家与服主能直接看到的行为：默认模式、按键提示、等待原因、管理命令、宝珠提示和版本警告。 */
final class UsabilityContracts {
    private static final String MODE="slashblade_legacy_compat.mode.";
    private static final List<String> failures=new ArrayList<>();
    private static int checks;
    /** 记录服务端发给玩家的提示。 */
    private static final class Listener extends FakePlayer {
        final List<Component> bar=new ArrayList<>(),chat=new ArrayList<>();
        Listener(ServerLevel level,String name){super(level,new GameProfile(UUID.randomUUID(),name));
            // Forge 的登录处理需要真实通道。
            var link=new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);new io.netty.channel.embedded.EmbeddedChannel(link);
            connection=new Silent(level.getServer(),link,this);
        }
        @Override public void displayClientMessage(Component text,boolean actionBar){(actionBar?bar:chat).add(text);}
        @Override public void sendSystemMessage(Component text,boolean actionBar){(actionBar?bar:chat).add(text);}
    }
    private static final class Silent extends net.minecraft.server.network.ServerGamePacketListenerImpl {
        Silent(MinecraftServer server,net.minecraft.network.Connection link,ServerPlayer player){super(server,link,player);}
        @Override public void send(net.minecraft.network.protocol.Packet<?> packet){}
        @Override public void send(net.minecraft.network.protocol.Packet<?> packet,net.minecraft.network.PacketSendListener listener){}
    }
    static void run(MinecraftServer server,Map<String,Object> report) {
        failures.clear();checks=0;var rows=new LinkedHashMap<String,Object>();report.put("usability",rows);
        var mode=LegacyCompat.DEFAULT_MODE.get();
        try {
            defaults(server);reasons(server);carried(server);nativeSwords(server);command(server);sphere(server);version();rows.put("texts",texts());
        } finally {LegacyCompat.DEFAULT_MODE.set(mode);}
        rows.put("checks",checks);rows.put("failures",List.copyOf(failures));
        if(!failures.isEmpty())throw new AssertionError("Usability: "+failures);
    }
    private static Listener player(MinecraftServer server,String name) {
        var p=new Listener(server.overworld(),name);p.setPos(24,160,-8);p.setOnGround(true);server.overworld().addNewPlayer(p);
        var blade=ContractItems.blade();var state=BladeStateAccess.of(blade).orElseThrow();
        state.setDefaultBewitched(true);state.setBroken(false);state.setSealed(false);state.setProudSoulCount(1000);
        p.setItemInHand(InteractionHand.MAIN_HAND,blade);LegacyMode.bindInventory(p);return p;
    }
    private static void login(ServerPlayer p){MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(p));}
    private static void defaults(MinecraftServer server) {
        var p=player(server,"UseDefault");
        try {
            LegacyCompat.DEFAULT_MODE.set(LegacyCompat.CombatMode.MODERN);login(p);
            check(LegacyMode.modern(p) && !LegacyMode.legacy(p.getMainHandItem()),"new player starts in the server default mode");
            check(p.chat.stream().filter(t->key(t).equals(MODE+"hint")).count()==1,"first login explains the mode key once: "+p.chat);
            check(p.chat.stream().filter(t->key(t).equals(MODE+"hint")).allMatch(t->names(t,MODE+"name.modern") && keybind(t)),"hint names the current mode and the bound key");
            p.chat.clear();LegacyCompat.DEFAULT_MODE.set(LegacyCompat.CombatMode.LEGACY);login(p);
            check(LegacyMode.legacy(p),"undecided player follows a changed default");
            check(p.chat.stream().noneMatch(t->key(t).equals(MODE+"hint")),"later logins do not repeat the hint");
            LegacyMode.request(p);check(LegacyMode.modern(p),"fixture switches immediately");
            login(p);check(LegacyMode.modern(p),"own choice survives the server default");
            var next=player(server,"UseRespawn");
            try {
                MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(next,p,true));
                next.chat.clear();login(next);
                check(LegacyMode.modern(next) && next.chat.stream().noneMatch(t->key(t).equals(MODE+"hint")),"respawn keeps the choice and the shown hint");
            } finally {next.discard();}
        } finally {p.discard();}
        // 旧存档：切换过两次的玩家回到旧版，仍算自己选过；只是死亡重生过的玩家没有选过。
        for(long epoch:new long[]{2,0}) {
            var old=player(server,"UseOldSave");
            try {
                old.getPersistentData().putBoolean(LegacyMode.MODERN,false);if(epoch>0)old.getPersistentData().putLong("slashblade_legacy_compat.mode_epoch",epoch);
                LegacyCompat.DEFAULT_MODE.set(LegacyCompat.CombatMode.MODERN);login(old);
                check(LegacyMode.modern(old)==(epoch==0),"old save with "+epoch+" switches");
            } finally {old.discard();LegacyCompat.DEFAULT_MODE.set(LegacyCompat.CombatMode.LEGACY);}
        }
        var off=player(server,"UseDisabled");
        try {LegacyCompat.LEGACY_COMBAT.set(false);login(off);check(off.chat.stream().noneMatch(t->key(t).equals(MODE+"hint")),"no key hint while the legacy system is off");}
        finally {LegacyCompat.LEGACY_COMBAT.set(true);off.discard();}
    }
    private static void reasons(MinecraftServer server) {
        var p=player(server,"UseReason");
        var input=LegacyCapabilities.input(p);
        try {
            check(LegacyMode.blocker(p)==null && LegacyMode.ready(p),"idle fixture has no blocker: "+LegacyMode.blocker(p));
            p.setOnGround(false);check("air".equals(LegacyMode.blocker(p)),"airborne reason");
            LegacyMode.request(p);
            check(p.bar.size()==1 && key(p.bar.get(0)).equals(MODE+"waiting") && names(p.bar.get(0),MODE+"wait.air") && names(p.bar.get(0),MODE+"name.modern") && keybind(p.bar.get(0)),"request explains what it waits for: "+p.bar);
            for(int i=0;i<39;i++){InputClock.next(p);p.setOnGround(false);post(p);}
            check(p.bar.size()==1,"unchanged reason is not resent every tick: "+p.bar.size());
            for(int i=0;i<3;i++){InputClock.next(p);p.setOnGround(false);post(p);}
            check(p.bar.size()==2,"reason is shown again before the overlay fades: "+p.bar.size());
            for(int i=0;i<6;i++)InputClock.next(p);
            p.setOnGround(true);input.getCommands().add(InputCommand.R_DOWN);post(p);
            check(p.bar.size()==3 && names(p.bar.get(2),MODE+"wait.input"),"a new reason replaces the old one: "+p.bar);
            input.getCommands().clear();post(p);
            check(LegacyMode.modern(p) && key(p.bar.get(p.bar.size()-1)).equals(MODE+"modern"),"switch completes once nothing blocks it");
            p.startUsingItem(InteractionHand.MAIN_HAND);check("using".equals(LegacyMode.blocker(p)),"item use reason: "+LegacyMode.blocker(p));p.stopUsingItem();
            p.getPersistentData().putInt("sb.avoid.counter",1);check("move".equals(LegacyMode.blocker(p)),"dodge reason");p.getPersistentData().remove("sb.avoid.counter");
        } finally {input.getCommands().clear();p.discard();}
    }
    private static void carried(MinecraftServer server) {
        var p=player(server,"UseCarry");
        try {
            p.setOnGround(false);LegacyMode.request(p);check(LegacyMode.pending(p),"pending fixture");
            MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerChangedDimensionEvent(p,Level.NETHER,Level.OVERWORLD));
            check(LegacyMode.pending(p),"changing dimension keeps the request");
            var next=player(server,"UseCarryNext");
            try {
                MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(next,p,true));
                check(LegacyMode.pending(next) && !LegacyMode.pending(p),"respawn keeps the request");
                post(next);check(LegacyMode.modern(next) && !LegacyMode.pending(next),"kept request completes");
            } finally {next.discard();}
        } finally {p.discard();}
    }
    private static void nativeSwords(MinecraftServer server) {
        for(String kind:List.of("in a target","in a block","in flight")) {
            var p=player(server,"UseNative");var level=p.serverLevel();LegacyMode.request(p);
            var target=EntityType.ZOMBIE.create(level);target.setNoAi(true);target.setPos(24,160,-5);level.addFreshEntity(target);
            var sword=new EntityAbstractSummonedSword(RegistryEvents.SummonedSword,level);
            try {
                check(LegacyMode.modern(p),"modern fixture");sword.setShooter(p);
                if(kind.equals("in a block")){var tag=new CompoundTag();sword.saveWithoutId(tag);tag.putBoolean("inGround",true);sword.load(tag);sword.setShooter(p);}
                sword.setPos(24,161,-5);if(kind.equals("in a target"))sword.setHitEntity(target);
                check(level.addFreshEntity(sword),"native sword joins");
                boolean stuck=!kind.equals("in flight");
                check(stuck?LegacyMode.ready(p):"sword".equals(LegacyMode.blocker(p)),"native sword "+kind+": "+LegacyMode.blocker(p));
                check(!sword.isRemoved(),"readiness check keeps the native sword "+kind);
                LegacyMode.request(p);check(LegacyMode.legacy(p)==stuck && sword.isRemoved()==stuck,"switch back with a native sword "+kind);
            } finally {sword.discard();target.discard();p.discard();}
        }
    }
    private static void command(MinecraftServer server) {
        var p=player(server,"UseCommand");var dispatcher=server.getCommands().getDispatcher();
        try {
            var admin=p.createCommandSourceStack().withPermission(2);var guest=p.createCommandSourceStack().withPermission(0);
            check(dispatcher.execute("slashblade_legacy mode get @s",admin)==0,"query reports legacy");
            check(dispatcher.execute("slashblade_legacy mode set @s modern",admin)==1 && LegacyMode.modern(p),"operator switches a player");
            check(dispatcher.execute("slashblade_legacy mode get @s",admin)==1,"query reports modern");
            check(dispatcher.execute("slashblade_legacy mode set @s modern",admin)==0 && LegacyMode.modern(p),"same mode changes nothing");
            p.setOnGround(false);
            check(dispatcher.execute("slashblade_legacy mode set @s legacy",admin)==1 && LegacyMode.modern(p) && LegacyMode.pending(p),"operator does not interrupt an action");
            p.setOnGround(true);post(p);check(LegacyMode.legacy(p),"queued operator change completes");
            LegacyCompat.DEFAULT_MODE.set(LegacyCompat.CombatMode.MODERN);login(p);check(LegacyMode.legacy(p),"operator choice survives the default");
            boolean denied=false;try{dispatcher.execute("slashblade_legacy mode set @s modern",guest);}catch(com.mojang.brigadier.exceptions.CommandSyntaxException expected){denied=true;}
            check(denied && LegacyMode.legacy(p),"command needs permission level 2");
            LegacyCompat.LEGACY_COMBAT.set(false);
            check(dispatcher.execute("slashblade_legacy mode set @s modern",admin)==0 && !LegacyMode.modern(p),"command respects the master switch");
        } catch(com.mojang.brigadier.exceptions.CommandSyntaxException failure) {check(false,"command syntax: "+failure.getMessage());}
        finally {LegacyCompat.LEGACY_COMBAT.set(true);LegacyCompat.DEFAULT_MODE.set(LegacyCompat.CombatMode.LEGACY);p.discard();}
    }
    private static void sphere(MinecraftServer server) {
        var p=player(server,"UseSphere");var level=p.serverLevel();
        var stand=RegistryEvents.BladeStand.create(level);stand.setPos(24,160,-7);stand.setItem(p.getMainHandItem().copy());level.addFreshEntity(stand);
        try {
            BladeStateAccess.of(stand.getItem()).orElseThrow().setProudSoulCount(200);
            var soul=new ItemStack(BladeApi.PROUDSOUL_SPHERE.get(),3);p.setItemInHand(InteractionHand.MAIN_HAND,soul);hit(stand,p);
            check(soul.getCount()==3 && souls(stand)==200 && !SummonedBladeMode.enabled(stand.getItem()),"sphere is kept when the blade lacks Power: "+soul.getCount()+" left, "+souls(stand)+" souls");
            check(!p.bar.isEmpty() && key(p.bar.get(p.bar.size()-1)).equals("slashblade_legacy_compat.sb.needs_power_feed"),"player is told why SB did not toggle: "+p.bar);
            p.setShiftKeyDown(true);hit(stand,p);check(soul.getCount()==2 && souls(stand)==600,"sneaking still feeds the sphere");p.setShiftKeyDown(false);
            var fragment=new ItemStack(BladeApi.PROUDSOUL.get(),2);p.setItemInHand(InteractionHand.MAIN_HAND,fragment);hit(stand,p);
            check(fragment.getCount()==1 && souls(stand)==800,"other souls still feed without sneaking");
            var powered=stand.getItem().copy();powered.enchant(Enchantments.POWER_ARROWS,1);stand.setItem(powered);p.setItemInHand(InteractionHand.MAIN_HAND,soul);hit(stand,p);
            check(soul.getCount()==1 && SummonedBladeMode.enabled(stand.getItem()) && souls(stand)==800,"Power blade toggles SB");
        } finally {stand.discard();p.discard();}
    }
    private static void hit(Entity stand,ServerPlayer p){stand.invulnerableTime=0;stand.hurt(p.damageSources().playerAttack(p),1);}
    private static int souls(mods.flammpfeil.slashblade.entity.BladeStandEntity stand){return BladeStateAccess.of(stand.getItem()).orElseThrow().getProudSoulCount();}
    private static void version() {
        for(String known:List.of("1.1.22","1.9.65","1.9.68"))check(!LegacyCompat.newerThanTested(known),"tested or older version "+known);
        for(String newer:List.of("1.9.69","1.10.0","2.0"))check(LegacyCompat.newerThanTested(newer),"untested newer version "+newer);
    }
    /** 每个提示和配置项在两种语言里都有文字。 */
    private static int texts() {
        var keys=new TreeSet<>(List.of(MODE+"waiting",MODE+"hint",MODE+"name.legacy",MODE+"name.modern","slashblade_legacy_compat.sb.needs_power","slashblade_legacy_compat.sb.needs_power_feed",
                "slashblade_legacy_compat.command.mode.get","slashblade_legacy_compat.command.mode.get_pending","slashblade_legacy_compat.command.mode.set"));
        for(String reason:List.of("dead","container","using","input","move","air","combo","sword"))keys.add(MODE+"wait."+reason);
        for(String language:List.of("zh_cn","en_us"))try(var in=LegacyCompat.class.getResourceAsStream("/assets/slashblade_legacy_compat/lang/"+language+".json")) {
            var texts=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(String key:keys)check(texts.has(key) && !texts.get(key).getAsString().isBlank(),language+" is missing "+key);
        } catch(java.io.IOException failure){throw new java.io.UncheckedIOException(failure);}
        return keys.size();
    }
    private static void post(ServerPlayer p){MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END,p));}
    private static String key(Component text){return text.getContents() instanceof TranslatableContents t?t.getKey():"";}
    private static boolean names(Component text,String key){return text.getContents() instanceof TranslatableContents t && Arrays.stream(t.getArgs()).anyMatch(a->a instanceof Component c && key(c).equals(key));}
    private static boolean keybind(Component text){return text.getContents() instanceof TranslatableContents t && Arrays.stream(t.getArgs()).anyMatch(a->a instanceof Component c && c.getContents() instanceof KeybindContents k && k.getName().equals("key.slashblade_legacy_compat.toggle_mode"));}
    private static void check(boolean value,String message){checks++;if(!value)failures.add(message);}
}

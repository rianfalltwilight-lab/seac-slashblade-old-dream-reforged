package org.scex.slashbladelegacy.mixin;

import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.capability.slashblade.BladeStateAccess;
import mods.flammpfeil.slashblade.capability.inputstate.CapabilityInputState;
import mods.flammpfeil.slashblade.item.SwordType;
import mods.flammpfeil.slashblade.registry.ComboStateRegistry;
import mods.flammpfeil.slashblade.util.InputCommand;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.scex.slashbladelegacy.LegacyCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Own r87 input resolution; retain events and budget committed clicks, not virtual/SA calls. */
@Mixin(value=ISlashBladeState.class,remap=false)
public interface LegacyInputBudgetMixin {
    /** Resharped 2.2.2+: an opted-in blade makes the client cancel the vanilla attack. The old combo graph owns the left click and still needs that hit. */
    @Inject(method="acceptsLeftClickCombo(Lnet/minecraft/world/entity/LivingEntity;)Z",at=@At("HEAD"),cancellable=true,require=0)
    private void legacyCompat$ownLeftClick(LivingEntity user,CallbackInfoReturnable<Boolean> result) {
        if(user instanceof net.minecraft.world.entity.player.Player && org.scex.slashbladelegacy.LegacyMode.legacy(user))result.setReturnValue(false);
    }
    @Inject(method="progressCombo(Lnet/minecraft/world/entity/LivingEntity;Z)Lnet/minecraft/resources/ResourceLocation;",
            at=@At("HEAD"),cancellable=true)
    private void legacyCompat$budget(LivingEntity user,boolean virtual,CallbackInfoReturnable<ResourceLocation> result) {
        if(!org.scex.slashbladelegacy.LegacyMode.legacy(user) || !(user instanceof net.minecraft.world.entity.player.Player player))return;
        var blade=player.getMainHandItem();var state=(ISlashBladeState)(Object)this;
        if(BladeStateAccess.of(blade).isEmpty()
                || SwordType.from(blade).contains(SwordType.NOSCABBARD))return;
        var commands=player.getData(CapabilityInputState.INPUT_STATE).getCommands();
        if(!commands.contains(InputCommand.R_CLICK) && !commands.contains(InputCommand.L_CLICK))return;
        if(!virtual && player instanceof ServerPlayer serverPlayer && !org.scex.slashbladelegacy.LegacyInputBudget.accept(serverPlayer)) {
            result.setReturnValue(ComboStateRegistry.NONE.getId());return;
        }
        var currentId=state.resolvCurrentComboState(player);
        var current=ComboStateRegistry.REGISTRY.get(currentId);
        if(current==null){result.setReturnValue(ComboStateRegistry.NONE.getId());return;}
        var event=new mods.flammpfeil.slashblade.event.SlashBladeEvent.NextComboEvent(blade,state,player,current.getNext(player));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        var next=event.getNextCombo();
        if(next==null || !ComboStateRegistry.REGISTRY.containsKey(next) || next.equals(currentId)) {
            result.setReturnValue(ComboStateRegistry.NONE.getId());return;
        }
        // A foreign comboRoot priority must not silently override the accepted old input graph.
        if(!virtual && player.getMainHandItem()==blade)state.updateComboSeq(player,next);
        result.setReturnValue(next);
    }
}

package org.scex.slashbladelegacy;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;

/** 管理员查看和指定玩家的战斗模式。 */
public final class LegacyModeCommand {
    private static final String TEXT = "slashblade_legacy_compat.command.mode.";
    private LegacyModeCommand() {}
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("slashblade_legacy").requires(source -> source.hasPermission(2))
                .then(Commands.literal("mode")
                        .then(Commands.literal("get").then(Commands.argument("player", EntityArgument.player())
                                .executes(LegacyModeCommand::get)))
                        .then(Commands.literal("set").then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.literal("legacy").executes(context -> set(context, false)))
                                .then(Commands.literal("modern").executes(context -> set(context, true)))))));
    }
    /** 返回 1 表示重锋模式，0 表示旧版模式，便于命令方块判断。 */
    private static int get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        var player = EntityArgument.getPlayer(context, "player");
        boolean modern = LegacyMode.modern(player);
        context.getSource().sendSuccess(() -> Component.translatable(TEXT + (LegacyMode.pending(player) ? "get_pending" : "get"),
                player.getDisplayName(), LegacyMode.name(modern)), false);
        return modern ? 1 : 0;
    }
    /** 返回已切换和等待切换的人数。 */
    private static int set(CommandContext<CommandSourceStack> context, boolean modern) throws CommandSyntaxException {
        int done = 0, waiting = 0, unchanged = 0;
        for (var player : EntityArgument.getPlayers(context, "players")) switch (LegacyMode.set(player, modern)) {
            case DISABLED -> {
                context.getSource().sendFailure(Component.translatable("slashblade_legacy_compat.mode.disabled"));
                return 0;
            }
            case DONE -> done++;
            case WAITING -> waiting++;
            case UNCHANGED -> unchanged++;
        }
        var text = Component.translatable(TEXT + "set", LegacyMode.name(modern), done, waiting, unchanged);
        context.getSource().sendSuccess(() -> text, true);
        return done + waiting;
    }
}

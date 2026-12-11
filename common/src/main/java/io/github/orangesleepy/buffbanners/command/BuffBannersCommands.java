package io.github.orangesleepy.buffbanners.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.orangesleepy.buffbanners.buff.KillTracker;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.MobColors;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.util.Comparator;
import java.util.Map;

/**
 * /buffbanners kills: your kill count per mob and progress to the next banner.
 * /buffbanners kills &lt;player&gt;: same for another player (operators only).
 */
public final class BuffBannersCommands {
    private BuffBannersCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("buffbanners")
                .then(Commands.literal("kills")
                        .executes(context -> showKills(context.getSource(), context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> showKills(context.getSource(), EntityArgument.getPlayer(context, "player"))))));
    }

    private static int showKills(CommandSourceStack source, ServerPlayer player) throws CommandSyntaxException {
        Map<String, Integer> kills = KillTracker.get(source.getServer()).getAllKills(player.getUUID());
        if (kills.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.buffbanners.kills.none", player.getDisplayName()), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("command.buffbanners.kills.header", player.getDisplayName())
                .withStyle(ChatFormatting.GOLD), false);

        BuffBannersConfig config = BuffBannersConfig.get();
        kills.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> {
                    ResourceLocation id = ResourceLocation.tryParse(entry.getKey());
                    EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
                    if (type == null) {
                        return;
                    }
                    int total = entry.getValue();
                    Component name = type.getDescription().copy()
                            .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(MobColors.textColor(BannerData.of(type, 1)))));
                    int required = config.killsRequired(type);
                    Component line;
                    if (required <= 0) {
                        line = Component.translatable("command.buffbanners.kills.no_banner", name, total);
                    } else {
                        int earned = config.bannersEarnedBefore(required, total + 1L);
                        long previous = config.killsForBanner(required, earned);
                        long next = config.killsForBanner(required, earned + 1);
                        line = Component.translatable("command.buffbanners.kills.entry",
                                name, total, earned, total - previous, next - previous);
                    }
                    source.sendSuccess(() -> line, false);
                });
        return kills.size();
    }
}

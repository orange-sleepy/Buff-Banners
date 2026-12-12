package io.github.orangesleepy.buffbanners.item;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.function.BooleanSupplier;

public class BuffBannerItem extends StandingAndWallBlockItem {
    public BuffBannerItem(Block standing, Block wall, Properties properties) {
        super(standing, wall, Direction.DOWN, properties);
    }

    public static ItemStack create(EntityType<?> type, int level) {
        return create(BannerData.of(type, level));
    }

    public static ItemStack create(BannerData data) {
        ItemStack stack = new ItemStack(ModContent.BUFF_BANNER_ITEM);
        stack.set(ModContent.BANNER_DATA, data);
        return stack;
    }

    /** "Zombie Banner II", in the banner's color. Named like an enchanted book level. */
    public static Component displayName(BannerData data) {
        return Component.translatable("item.buffbanners.buff_banner.mob", data.targetName(), roman(data.level()))
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(MobColors.textColor(data))));
    }

    @Override
    public Component getName(ItemStack stack) {
        BannerData data = stack.get(ModContent.BANNER_DATA);
        return data == null ? super.getName(stack) : displayName(data);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BannerData data = stack.get(ModContent.BANNER_DATA);
        if (data == null) {
            return;
        }
        // The bonuses are the same for every banner, so they only show with Shift held.
        boolean details = SHIFT_DOWN.getAsBoolean();
        describe(data, data.radius(), details, tooltip);
        if (!details) {
            tooltip.add(Component.translatable("tooltip.buffbanners.shift").withStyle(ChatFormatting.DARK_GRAY));
        }
        BuffBannersConfig config = BuffBannersConfig.get();
        if (data.level() < config.maxLevel) {
            tooltip.add(Component.translatable("tooltip.buffbanners.combine")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("tooltip.buffbanners.max_level").withStyle(ChatFormatting.GOLD));
        }
        data.entityType().flatMap(BannerGroups::groupOf).ifPresent(group -> tooltip.add(
                Component.translatable("tooltip.buffbanners.group_hint",
                        BannerGroups.ingredientsNeeded(group), BannerGroups.name(group))
                        .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
    }

    /**
     * Whether Shift is held. Set by the client; the server never builds tooltips.
     * Kept as a hook so this class doesn't load client-only classes.
     */
    public static BooleanSupplier SHIFT_DOWN = () -> false;

    /** Zone, (optionally) bonuses and, for groups, mobs covered. Shared by the item tooltip and Jade. */
    public static void describe(BannerData data, int radius, boolean bonuses, List<Component> lines) {
        BuffBannersConfig config = BuffBannersConfig.get();
        Component target = data.targetName();
        lines.add(Component.translatable("tooltip.buffbanners.radius", radius).withStyle(ChatFormatting.GRAY));
        if (bonuses) {
            lines.add(Component.translatable("tooltip.buffbanners.attack", percent(config.damageBonus), target)
                    .withStyle(ChatFormatting.BLUE));
            lines.add(Component.translatable("tooltip.buffbanners.defense", percent(config.damageReduction), target)
                    .withStyle(ChatFormatting.BLUE));
        }
        if (data.group()) {
            List<EntityType<?>> members = data.members();
            int shown = Math.min(members.size(), 6);
            net.minecraft.network.chat.MutableComponent list = Component.empty();
            for (int i = 0; i < shown; i++) {
                if (i > 0) {
                    list.append(", ");
                }
                list.append(members.get(i).getDescription());
            }
            if (members.size() > shown) {
                list.append(Component.translatable("tooltip.buffbanners.and_more", members.size() - shown));
            }
            lines.add(Component.translatable("tooltip.buffbanners.members", list).withStyle(ChatFormatting.GRAY));
        }
    }

    private static long percent(double value) {
        return Math.round(value * 100);
    }

    public static String roman(int number) {
        if (number <= 0 || number > 3999) {
            return Integer.toString(number);
        }
        int[] values = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] symbols = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            while (number >= values[i]) {
                number -= values[i];
                out.append(symbols[i]);
            }
        }
        return out.toString();
    }
}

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

public class BuffBannerItem extends StandingAndWallBlockItem {
    public BuffBannerItem(Block standing, Block wall, Properties properties) {
        super(standing, wall, properties, Direction.DOWN);
    }

    public static ItemStack create(EntityType<?> type, int level) {
        ItemStack stack = new ItemStack(ModContent.BUFF_BANNER_ITEM);
        stack.set(ModContent.BANNER_DATA, BannerData.of(type, level));
        return stack;
    }

    public static Component mobName(BannerData data) {
        return data.entityType()
                .map(EntityType::getDescription)
                .orElseGet(() -> Component.translatable("tooltip.buffbanners.unknown_mob"));
    }

    @Override
    public Component getName(ItemStack stack) {
        BannerData data = stack.get(ModContent.BANNER_DATA);
        if (data == null) {
            return super.getName(stack);
        }
        // Named like an enchanted book level: "Zombie Banner II", in the banner's color.
        return Component.translatable("item.buffbanners.buff_banner.mob", mobName(data), roman(data.level()))
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(MobColors.textColor(data))));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BannerData data = stack.get(ModContent.BANNER_DATA);
        if (data == null) {
            return;
        }
        BuffBannersConfig config = BuffBannersConfig.get();
        Component mob = mobName(data);
        tooltip.add(Component.translatable("tooltip.buffbanners.radius", data.radius())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.buffbanners.attack", percent(config.damageBonus), mob)
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.buffbanners.defense", percent(config.damageReduction), mob)
                .withStyle(ChatFormatting.BLUE));
        if (data.level() < config.maxLevel) {
            tooltip.add(Component.translatable("tooltip.buffbanners.combine")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("tooltip.buffbanners.max_level").withStyle(ChatFormatting.GOLD));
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

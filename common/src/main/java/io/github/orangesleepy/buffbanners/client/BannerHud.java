package io.github.orangesleepy.buffbanners.client;

import io.github.orangesleepy.buffbanners.block.BuffBannerBlockEntity;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.Map;
import java.util.TreeMap;

/**
 * Shows, next to the status effects, one icon per banner zone the player stands in:
 * the banner as it looks in the inventory, with its level.
 */
public final class BannerHud {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("hud/effect_background");
    private static final int SIZE = 24;
    private static final int SPACING = 25;
    private static final int ROW = 26;

    private BannerHud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (!BuffBannersConfig.get().showBannerHud || minecraft.options.hideGui || player == null || minecraft.level == null) {
            return;
        }

        // Strongest banner per mob whose zone contains the player, sorted by mob id.
        Map<String, BannerData> active = new TreeMap<>();
        AABB playerBox = player.getBoundingBox();
        for (BuffBannerBlockEntity banner : BuffBannerBlockEntity.clientLoaded()) {
            BannerData data = banner.getData();
            if (data == null || banner.isRemoved() || banner.getLevel() != minecraft.level
                    || !banner.getZone().intersects(playerBox)) {
                continue;
            }
            active.merge((data.group() ? "group:" : "mob:") + data.target(), data, (a, b) -> a.level() >= b.level() ? a : b);
        }
        if (active.isEmpty()) {
            return;
        }

        // Same place as vanilla effects (top right), on the row below them.
        int y = minecraft.isDemo() ? 16 : 1;
        boolean beneficial = false;
        boolean harmful = false;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (effect.showIcon()) {
                if (effect.getEffect().value().isBeneficial()) {
                    beneficial = true;
                } else {
                    harmful = true;
                }
            }
        }
        if (harmful) {
            y += ROW * 2;
        } else if (beneficial) {
            y += ROW;
        }

        int x = graphics.guiWidth();
        for (BannerData data : active.values()) {
            x -= SPACING;
            drawIcon(graphics, minecraft, data, x, y);
        }
    }

    private static void drawIcon(GuiGraphics graphics, Minecraft minecraft, BannerData data, int x, int y) {
        graphics.blitSprite(BACKGROUND, x, y, SIZE, SIZE);
        ItemStack stack = new ItemStack(ModContent.BUFF_BANNER_ITEM);
        stack.set(ModContent.BANNER_DATA, data);
        graphics.renderItem(stack, x + 4, y + 4);

        if (data.level() > 1) {
            String level = BuffBannerItem.roman(data.level());
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            graphics.drawString(minecraft.font, level, x + SIZE - 2 - minecraft.font.width(level), y + SIZE - 9, BuffBannersClient.LEVEL_COLOR, true);
            graphics.pose().popPose();
        }
    }
}

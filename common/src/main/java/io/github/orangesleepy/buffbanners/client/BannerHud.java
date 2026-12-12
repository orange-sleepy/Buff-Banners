package io.github.orangesleepy.buffbanners.client;

import io.github.orangesleepy.buffbanners.block.BuffBannerBlockEntity;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Shows, next to the status effects, one icon per banner zone the player stands in:
 * the banner as it looks in the inventory, with its level in the same corner as on item slots.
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

        List<BannerData> active = activeBanners(minecraft, player);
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

        // Past the limit, the last slot shows how many more banners are active.
        int max = Math.max(1, BuffBannersConfig.get().hudMaxIcons);
        boolean overflow = active.size() > max;
        int shown = overflow ? max - 1 : active.size();
        int x = graphics.guiWidth();
        for (int i = 0; i < shown; i++) {
            x -= SPACING;
            drawIcon(graphics, minecraft, active.get(i), x, y);
        }
        if (overflow) {
            x -= SPACING;
            graphics.blitSprite(RenderType::guiTextured, BACKGROUND, x, y, SIZE, SIZE);
            String more = "+" + (active.size() - shown);
            graphics.drawString(minecraft.font, more, x + (SIZE - minecraft.font.width(more)) / 2, y + 8,
                    BuffBannersClient.LEVEL_COLOR, true);
        }
    }

    /**
     * Banners whose zone contains the player: one per mob or group (the highest level),
     * groups first. A mob banner is left out when an active group banner already covers its mob,
     * since the bonus is the same.
     */
    private static List<BannerData> activeBanners(Minecraft minecraft, LocalPlayer player) {
        Map<String, BannerData> byTarget = new TreeMap<>();
        AABB playerBox = player.getBoundingBox();
        for (BuffBannerBlockEntity banner : BuffBannerBlockEntity.clientLoaded()) {
            BannerData data = banner.getData();
            if (data == null || banner.isRemoved() || banner.getLevel() != minecraft.level
                    || !banner.getZone().intersects(playerBox)) {
                continue;
            }
            // "0" sorts groups before mobs.
            byTarget.merge((data.group() ? "0:" : "1:") + data.target(), data, (a, b) -> a.level() >= b.level() ? a : b);
        }
        List<BannerData> groups = byTarget.values().stream().filter(BannerData::group).toList();
        List<BannerData> result = new ArrayList<>();
        for (BannerData data : byTarget.values()) {
            boolean covered = !data.group() && data.entityType()
                    .map(type -> groups.stream().anyMatch(group -> group.appliesTo(type)))
                    .orElse(false);
            if (!covered) {
                result.add(data);
            }
        }
        return result;
    }

    private static void drawIcon(GuiGraphics graphics, Minecraft minecraft, BannerData data, int x, int y) {
        graphics.blitSprite(RenderType::guiTextured, BACKGROUND, x, y, SIZE, SIZE);
        ItemStack stack = BuffBannerItem.create(data);
        graphics.renderItem(stack, x + 4, y + 4);
        // Same decorations as in the inventory, so the level sits in the same corner.
        graphics.renderItemDecorations(minecraft.font, stack, x + 4, y + 4);
    }
}

package io.github.orangesleepy.buffbanners.integration.jade;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;

import java.util.ArrayList;
import java.util.List;

enum BannerTooltip implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID = BuffBanners.id("banner");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BannerData data = BuffBannersJadePlugin.bannerAt(accessor);
        if (data == null) {
            return;
        }
        tooltip.replace(JadeIds.CORE_OBJECT_NAME, BuffBannerItem.displayName(data));
        List<Component> lines = new ArrayList<>();
        BuffBannersJadePlugin.describe(data, BuffBannersJadePlugin.radiusAt(accessor, data), lines);
        lines.forEach(tooltip::add);
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}

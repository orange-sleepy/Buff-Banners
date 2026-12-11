package io.github.orangesleepy.buffbanners.integration.jade;

import io.github.orangesleepy.buffbanners.block.AbstractBuffBannerBlock;
import io.github.orangesleepy.buffbanners.block.BuffBannerBlockEntity;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/**
 * Jade support: looking at a banner shows its name (mob and level), its zone and, for groups, its mobs.
 * Only loaded by Jade, so the mod works without it.
 */
@WailaPlugin
public class BuffBannersJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(BannerTooltip.INSTANCE, AbstractBuffBannerBlock.class);
    }

    /** Reads the banner from the client's copy of the block entity, which the server keeps in sync. */
    static BannerData bannerAt(snownee.jade.api.BlockAccessor accessor) {
        if (!(accessor.getBlockState().getBlock() instanceof AbstractBuffBannerBlock block)) {
            return null;
        }
        var main = block.mainPos(accessor.getPosition(), accessor.getBlockState());
        return accessor.getLevel().getBlockEntity(main) instanceof BuffBannerBlockEntity banner ? banner.getData() : null;
    }

    static int radiusAt(snownee.jade.api.BlockAccessor accessor, BannerData data) {
        if (accessor.getBlockState().getBlock() instanceof AbstractBuffBannerBlock block
                && accessor.getLevel().getBlockEntity(block.mainPos(accessor.getPosition(), accessor.getBlockState()))
                instanceof BuffBannerBlockEntity banner) {
            return banner.getRadius();
        }
        return data.radius();
    }

    static void describe(BannerData data, int radius, java.util.List<net.minecraft.network.chat.Component> lines) {
        BuffBannerItem.describe(data, radius, false, lines);
    }
}

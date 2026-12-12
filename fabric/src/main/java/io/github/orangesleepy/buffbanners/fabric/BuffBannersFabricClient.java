package io.github.orangesleepy.buffbanners.fabric;

import io.github.orangesleepy.buffbanners.client.BannerHud;
import io.github.orangesleepy.buffbanners.client.BannerTint;
import io.github.orangesleepy.buffbanners.mixin.client.ItemTintSourcesAccessor;
import io.github.orangesleepy.buffbanners.client.BuffBannerRenderer;
import io.github.orangesleepy.buffbanners.client.BuffBannersClient;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class BuffBannersFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BuffBannersClient.init();
        ColorProviderRegistry.BLOCK.register(BuffBannersClient::blockColor, ModContent.BUFF_BANNER, ModContent.WALL_BUFF_BANNER);
        ItemTintSourcesAccessor.buffbanners$idMapper().put(BannerTint.ID, BannerTint.MAP_CODEC);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ModContent.BUFF_BANNER, ModContent.WALL_BUFF_BANNER);
        BlockEntityRenderers.register(ModContent.BUFF_BANNER_BLOCK_ENTITY, BuffBannerRenderer::new);
        HudRenderCallback.EVENT.register(BannerHud::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> BuffBannersClient.renderZones(context.camera()));
    }
}

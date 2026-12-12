package io.github.orangesleepy.buffbanners.neoforge;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.client.BannerHud;
import io.github.orangesleepy.buffbanners.client.BannerTint;
import io.github.orangesleepy.buffbanners.client.BuffBannerRenderer;
import io.github.orangesleepy.buffbanners.client.BuffBannersClient;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

final class BuffBannersNeoForgeClient {
    private BuffBannersNeoForgeClient() {
    }

    static void init(IEventBus modBus) {
        BuffBannersClient.init();
        modBus.addListener(BuffBannersNeoForgeClient::onBlockColors);
        modBus.addListener(BuffBannersNeoForgeClient::onItemColors);
        modBus.addListener(BuffBannersNeoForgeClient::onRenderers);
        modBus.addListener(BuffBannersNeoForgeClient::onGuiLayers);
        NeoForge.EVENT_BUS.addListener(BuffBannersNeoForgeClient::onRenderLevel);
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(BuffBannersClient::blockColor, ModContent.BUFF_BANNER, ModContent.WALL_BUFF_BANNER);
    }

    private static void onItemColors(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(BannerTint.ID, BannerTint.MAP_CODEC);
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModContent.BUFF_BANNER_BLOCK_ENTITY, BuffBannerRenderer::new);
    }

    private static void onGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EFFECTS, BuffBanners.id("banner_buffs"), BannerHud::render);
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            BuffBannersClient.renderZones(event.getCamera());
        }
    }
}

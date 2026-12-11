package io.github.orangesleepy.buffbanners.neoforge;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import io.github.orangesleepy.buffbanners.buff.KillTracker;
import io.github.orangesleepy.buffbanners.command.BuffBannersCommands;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Set;
import java.util.function.BiFunction;

@Mod(BuffBanners.MOD_ID)
public class BuffBannersNeoForge {
    public BuffBannersNeoForge(IEventBus modBus, ModContainer container) {
        BuffBanners.init(FMLPaths.CONFIGDIR.get());
        modBus.addListener(BuffBannersNeoForge::register);
        NeoForge.EVENT_BUS.addListener(BuffBannersNeoForge::onLogout);
        NeoForge.EVENT_BUS.addListener(BuffBannersNeoForge::onServerStopped);
        NeoForge.EVENT_BUS.addListener(BuffBannersNeoForge::onRegisterCommands);
        // Lowest priority, and skipped if another mod cancelled the death.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, BuffBannersNeoForge::onDeath);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BuffBannersNeoForgeClient.init(modBus);
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> ModContent.registerComponents(helper::register));
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks(helper::register));
        event.register(Registries.ITEM, helper -> ModContent.registerItems(helper::register));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ModContent.registerBlockEntities(helper::register,
                new ModContent.BlockEntityTypeFactory() {
                    @Override
                    public <T extends BlockEntity> BlockEntityType<T> create(BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
                        return new BlockEntityType<>(factory::apply, Set.of(blocks), null);
                    }
                }));
        event.register(Registries.RECIPE_SERIALIZER, helper -> ModContent.registerRecipeSerializers(helper::register));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> ModContent.registerCreativeTabs(helper::register, CreativeModeTab::builder));
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        BuffBannersCommands.register(event.getDispatcher());
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        BuffTracker.clear();
    }

    private static void onDeath(LivingDeathEvent event) {
        KillTracker.onDeath(event.getEntity(), event.getSource(), event.getSource().getEntity() instanceof FakePlayer);
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BuffTracker.forget(event.getEntity().getUUID());
    }
}

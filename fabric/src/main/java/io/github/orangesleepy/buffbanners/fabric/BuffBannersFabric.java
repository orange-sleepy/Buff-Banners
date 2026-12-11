package io.github.orangesleepy.buffbanners.fabric;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import io.github.orangesleepy.buffbanners.buff.KillTracker;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import io.github.orangesleepy.buffbanners.command.BuffBannersCommands;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiFunction;
import net.minecraft.core.registries.BuiltInRegistries;

public class BuffBannersFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        BuffBanners.init(FabricLoader.getInstance().getConfigDir());

        ModContent.registerComponents((id, value) -> Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, value));
        ModContent.registerBlocks((id, value) -> Registry.register(BuiltInRegistries.BLOCK, id, value));
        ModContent.registerItems((id, value) -> Registry.register(BuiltInRegistries.ITEM, id, value));
        ModContent.registerBlockEntities((id, value) -> Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, value),
                new ModContent.BlockEntityTypeFactory() {
                    @Override
                    public <T extends BlockEntity> BlockEntityType<T> create(BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
                        return FabricBlockEntityTypeBuilder.create(factory::apply, blocks).build();
                    }
                });
        ModContent.registerRecipeSerializers((id, value) -> Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, value));
        ModContent.registerCreativeTabs((id, value) -> Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, value),
                FabricItemGroup::builder);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> BuffTracker.forget(handler.player.getUUID()));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> BuffBannersCommands.register(dispatcher));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BuffTracker.clear());
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) ->
                KillTracker.onDeath(entity, source, source.getEntity() instanceof FakePlayer));
    }
}

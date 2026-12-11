package io.github.orangesleepy.buffbanners.block;

import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

public class BuffBannerBlockEntity extends BlockEntity {
    /**
     * Banners currently loaded on the client, used to draw their zones and the HUD.
     * Only ever touched from the client thread: in singleplayer the server's banners must stay out of it.
     */
    private static final Set<BuffBannerBlockEntity> CLIENT_LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final int CHECK_INTERVAL = 10;

    private @Nullable BannerData data;
    /** Radius sent by the server, so the client draws the zone the server really uses. */
    private int syncedRadius = -1;

    public BuffBannerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.BUFF_BANNER_BLOCK_ENTITY, pos, state);
    }

    public static Set<BuffBannerBlockEntity> clientLoaded() {
        return CLIENT_LOADED;
    }

    public @Nullable BannerData getData() {
        return data;
    }

    public int getRadius() {
        if (level != null && level.isClientSide && syncedRadius > 0) {
            return syncedRadius;
        }
        return data == null ? 0 : data.radius();
    }

    public AABB getZone() {
        return new AABB(worldPosition).inflate(getRadius());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BuffBannerBlockEntity banner) {
        if (banner.data == null || Math.floorMod(level.getGameTime() + pos.hashCode(), CHECK_INTERVAL) != 0) {
            return;
        }
        List<EntityType<?>> targets = banner.data.members();
        if (targets.isEmpty()) {
            return;
        }
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, banner.getZone(), p -> !p.isSpectator())) {
            for (EntityType<?> type : targets) {
                BuffTracker.grant(player, type);
            }
        }
    }

    // ---- Saving and syncing ----

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (data != null) {
            BannerData.CODEC.encodeStart(NbtOps.INSTANCE, data).ifSuccess(encoded -> tag.put("banner", encoded));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        data = tag.contains("banner")
                ? BannerData.CODEC.parse(NbtOps.INSTANCE, tag.get("banner")).result().orElse(null)
                : null;
        syncedRadius = tag.contains("radius") ? tag.getInt("radius") : -1;
        if (level != null && level.isClientSide) {
            // New colors arrived: redraw the block.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putInt("radius", getRadius());
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        data = input.get(ModContent.BANNER_DATA);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (data != null) {
            builder.set(ModContent.BANNER_DATA, data);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("banner");
    }

    // ---- Client tracking ----

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level.isClientSide) {
            CLIENT_LOADED.add(this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null && level.isClientSide) {
            CLIENT_LOADED.add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide) {
            CLIENT_LOADED.remove(this);
        }
    }
}

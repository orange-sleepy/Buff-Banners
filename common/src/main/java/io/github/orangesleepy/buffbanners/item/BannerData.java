package io.github.orangesleepy.buffbanners.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.Optional;

/**
 * What a banner is for: the mob it targets and its level.
 * Stored on the item as a data component and on the placed block.
 */
public record BannerData(ResourceLocation entity, int level) {
    public static final Codec<BannerData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("entity").forGetter(BannerData::entity),
            Codec.intRange(1, 255).optionalFieldOf("level", 1).forGetter(BannerData::level)
    ).apply(instance, BannerData::new));

    public static final StreamCodec<ByteBuf, BannerData> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, BannerData::entity,
            ByteBufCodecs.VAR_INT, BannerData::level,
            BannerData::new);

    public static BannerData of(EntityType<?> type, int level) {
        return new BannerData(BuiltInRegistries.ENTITY_TYPE.getKey(type), level);
    }

    public Optional<EntityType<?>> entityType() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(entity);
    }

    public int radius() {
        return BuffBannersConfig.get().radiusForLevel(level);
    }
}

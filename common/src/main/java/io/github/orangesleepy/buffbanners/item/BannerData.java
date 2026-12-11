package io.github.orangesleepy.buffbanners.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.Optional;

/**
 * What a banner is for, and its level. The target is either one mob ({@code group == false},
 * target = entity id) or a group of mobs ({@code group == true}, target = group id, see {@link BannerGroups}).
 * Stored on the item as a data component and on the placed block.
 */
public record BannerData(ResourceLocation target, int level, boolean group) {
    public static final Codec<BannerData> CODEC = RecordCodecBuilder.<BannerData>create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("entity").forGetter(d -> d.group ? Optional.empty() : Optional.of(d.target)),
            ResourceLocation.CODEC.optionalFieldOf("group").forGetter(d -> d.group ? Optional.of(d.target) : Optional.empty()),
            Codec.intRange(1, 255).optionalFieldOf("level", 1).forGetter(BannerData::level)
    ).apply(instance, (entity, group, level) -> group
            .map(id -> new BannerData(id, level, true))
            .orElseGet(() -> new BannerData(entity.orElse(null), level, false))))
            .validate(d -> d.target == null ? DataResult.error(() -> "Banner needs an entity or a group") : DataResult.success(d));

    public static final StreamCodec<ByteBuf, BannerData> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, BannerData::target,
            ByteBufCodecs.VAR_INT, BannerData::level,
            ByteBufCodecs.BOOL, BannerData::group,
            BannerData::new);

    public static BannerData of(EntityType<?> type, int level) {
        return new BannerData(BuiltInRegistries.ENTITY_TYPE.getKey(type), level, false);
    }

    public static BannerData ofGroup(ResourceLocation group, int level) {
        return new BannerData(group, level, true);
    }

    public BannerData withLevel(int newLevel) {
        return new BannerData(target, newLevel, group);
    }

    /** The mob of a single-mob banner; empty for group banners. */
    public Optional<EntityType<?>> entityType() {
        return group ? Optional.empty() : BuiltInRegistries.ENTITY_TYPE.getOptional(target);
    }

    /** Every mob this banner works against, sorted by id. */
    public List<EntityType<?>> members() {
        return group ? BannerGroups.members(target) : entityType().map(List::<EntityType<?>>of).orElse(List.of());
    }

    public boolean appliesTo(EntityType<?> type) {
        return group ? BannerGroups.contains(target, type) : BuiltInRegistries.ENTITY_TYPE.getKey(type).equals(target);
    }

    /** "Zombie", or the group's name, e.g. "Undead". */
    public Component targetName() {
        if (group) {
            return BannerGroups.name(target);
        }
        return entityType().map(EntityType::getDescription)
                .orElseGet(() -> Component.translatable("tooltip.buffbanners.unknown_mob"));
    }

    public int radius() {
        return BuffBannersConfig.get().radiusForLevel(level);
    }
}

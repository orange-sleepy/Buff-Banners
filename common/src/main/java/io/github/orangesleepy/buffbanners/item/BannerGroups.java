package io.github.orangesleepy.buffbanners.item;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Mob groups for group banners. A group is an entity type tag under {@code banner_groups/}:
 * group {@code buffbanners:undead} is the tag {@code buffbanners:banner_groups/undead}.
 * Datapacks can add mobs to a group, or add new groups, with tag files.
 */
public final class BannerGroups {
    private static final String PREFIX = "banner_groups/";

    private BannerGroups() {
    }

    public static TagKey<EntityType<?>> tag(ResourceLocation group) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(group.getNamespace(), PREFIX + group.getPath()));
    }

    /** Every group, sorted by id. */
    public static List<ResourceLocation> all() {
        return BuiltInRegistries.ENTITY_TYPE.getTags()
                .map(set -> set.key().location())
                .filter(id -> id.getPath().startsWith(PREFIX))
                .map(id -> ResourceLocation.fromNamespaceAndPath(id.getNamespace(), id.getPath().substring(PREFIX.length())))
                .sorted(Comparator.comparing(ResourceLocation::toString))
                .toList();
    }

    public static List<EntityType<?>> members(ResourceLocation group) {
        return BuiltInRegistries.ENTITY_TYPE.get(tag(group))
                .map(set -> set.stream().map(Holder::value)
                        .sorted(Comparator.comparing(type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()))
                        .<EntityType<?>>map(type -> type)
                        .toList())
                .orElse(List.of());
    }

    public static boolean contains(ResourceLocation group, EntityType<?> type) {
        return type.is(tag(group));
    }

    /** Different mob banners needed to craft this group's banner. */
    public static int ingredientsNeeded(ResourceLocation group) {
        return Math.max(2, Math.min(BuffBannersConfig.get().groupBannerIngredients, members(group).size()));
    }

    /** The first group (by id) that contains this mob, if any. */
    public static Optional<ResourceLocation> groupOf(EntityType<?> type) {
        return all().stream().filter(group -> contains(group, type)).findFirst();
    }

    public static Component name(ResourceLocation group) {
        String fallback = group.getPath().isEmpty() ? group.toString()
                : Character.toUpperCase(group.getPath().charAt(0)) + group.getPath().substring(1).replace('_', ' ');
        return Component.translatableWithFallback("banner_group." + group.getNamespace() + "." + group.getPath(), fallback);
    }
}

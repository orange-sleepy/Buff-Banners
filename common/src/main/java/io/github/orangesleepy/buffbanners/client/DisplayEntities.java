package io.github.orangesleepy.buffbanners.client;

import io.github.orangesleepy.buffbanners.BuffBanners;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** One still, never-ticked copy of each mob, used to draw it on banners and in the HUD. */
public final class DisplayEntities {
    private static final Map<EntityType<?>, Optional<Entity>> ENTITIES = new HashMap<>();
    private static Level entitiesLevel;

    private DisplayEntities() {
    }

    public static @Nullable Entity get(EntityType<?> type, Level level) {
        if (level != entitiesLevel) {
            ENTITIES.clear();
            entitiesLevel = level;
        }
        return ENTITIES.computeIfAbsent(type, t -> {
            try {
                Entity entity = t.create(level);
                if (entity == null) {
                    return Optional.empty();
                }
                if (entity instanceof Mob mob) {
                    mob.setNoAi(true);
                }
                face(entity, 0.0F);
                return Optional.of(entity);
            } catch (RuntimeException e) {
                BuffBanners.LOGGER.debug("Could not create {} for display", t, e);
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** Marks a mob that failed to render so it is not tried again. */
    public static void disable(EntityType<?> type) {
        ENTITIES.put(type, Optional.empty());
    }

    public static void face(Entity entity, float yaw) {
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        entity.setXRot(0.0F);
        entity.xRotO = 0.0F;
        if (entity instanceof LivingEntity living) {
            living.yBodyRot = living.yBodyRotO = yaw;
            living.yHeadRot = living.yHeadRotO = yaw;
        }
    }
}

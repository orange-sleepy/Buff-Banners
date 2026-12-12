package io.github.orangesleepy.buffbanners.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.orangesleepy.buffbanners.BuffBanners;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.EntitySpawnReason;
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
    private static final Map<EntityType<?>, Bounds> BOUNDS = new HashMap<>();
    private static Level entitiesLevel;

    private DisplayEntities() {
    }

    public static @Nullable Entity get(EntityType<?> type, Level level) {
        if (level != entitiesLevel) {
            ENTITIES.clear();
            BOUNDS.clear();
            entitiesLevel = level;
        }
        return ENTITIES.computeIfAbsent(type, t -> {
            try {
                Entity entity = t.create(level, EntitySpawnReason.LOAD);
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

    /**
     * The space the mob's model really takes (wings, legs, tentacles included), in blocks,
     * with the mob facing south (yaw 0). Measured once by drawing the mob into a recorder.
     */
    public static Bounds bounds(Entity entity) {
        return BOUNDS.computeIfAbsent(entity.getType(), type -> {
            BoundsRecorder recorder = new BoundsRecorder();
            try {
                face(entity, 0.0F);
                render(entity, new PoseStack(), renderType -> recorder, LightTexture.FULL_BRIGHT);
            } catch (RuntimeException e) {
                BuffBanners.LOGGER.debug("Could not measure {}", type, e);
            }
            if (recorder.isEmpty()) {
                float half = entity.getBbWidth() / 2.0F;
                return new Bounds(-half, half, 0.0F, entity.getBbHeight(), -half, half);
            }
            return recorder.bounds();
        });
    }

    /** Draws the mob as it is now (pose, rotation), at the pose stack's origin. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void render(Entity entity, PoseStack pose, MultiBufferSource buffers, int light) {
        EntityRenderer renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 0.0F);
        renderer.render(state, pose, buffers, light);
    }

    public record Bounds(float minX, float maxX, float minY, float maxY, float minZ, float maxZ) {
        public float width() {
            return Math.max(maxX - minX, 0.01F);
        }

        public float height() {
            return Math.max(maxY - minY, 0.01F);
        }

        /**
         * Width when the mob is kept centered on its own axis (x = 0). Mobs are built around that
         * axis; centering on the bounds instead would shift mobs with a lopsided part, like the
         * Witch's bent hat.
         */
        public float centeredWidth() {
            return Math.max(2.0F * Math.max(Math.abs(minX), Math.abs(maxX)), 0.01F);
        }

        public float centerY() {
            return (minY + maxY) / 2.0F;
        }
    }

    /** Vertex consumer that only remembers the smallest box around every vertex it is given. */
    private static final class BoundsRecorder implements VertexConsumer {
        private float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        private float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        boolean isEmpty() {
            return minX > maxX;
        }

        Bounds bounds() {
            return new Bounds(minX, maxX, minY, maxY, minZ, maxZ);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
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

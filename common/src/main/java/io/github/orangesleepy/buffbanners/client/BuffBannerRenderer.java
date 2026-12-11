package io.github.orangesleepy.buffbanners.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.block.AbstractBuffBannerBlock;
import io.github.orangesleepy.buffbanners.block.BuffBannerBlockEntity;
import io.github.orangesleepy.buffbanners.block.WallBuffBannerBlock;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Draws a flat picture of the banner's mob on the cloth. */
public class BuffBannerRenderer implements BlockEntityRenderer<BuffBannerBlockEntity> {
    private static final Map<EntityType<?>, Optional<Entity>> ENTITIES = new HashMap<>();
    private static Level entitiesLevel;

    public BuffBannerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BuffBannerBlockEntity banner, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!BuffBannersConfig.get().renderMobEmblem || banner.getData() == null || banner.getLevel() == null) {
            return;
        }
        EntityType<?> type = banner.getData().entityType().orElse(null);
        if (type == null) {
            return;
        }
        Entity entity = displayEntity(type, banner.getLevel());
        if (entity == null) {
            return;
        }

        BlockState state = banner.getBlockState();
        boolean wall = state.getBlock() instanceof WallBuffBannerBlock;
        Direction facing = state.getValue(AbstractBuffBannerBlock.FACING);

        // Cloth geometry, in pixels, for a banner facing north (matches the block models).
        float clothFront = wall ? 13.0F : 7.0F;
        float clothCenterY = wall ? 1.0F : 15.0F;

        float scale = Math.min(0.62F / Math.max(entity.getBbWidth(), 0.1F), 1.05F / Math.max(entity.getBbHeight(), 0.1F));
        float height = entity.getBbHeight() * scale;

        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.translate(0.5F, clothCenterY / 16.0F - height / 2.0F, clothFront / 16.0F - 0.05F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(scale, scale, scale * 0.08F);
        try {
            EntityRenderer<? super Entity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            renderer.render(entity, 0.0F, 0.0F, pose, buffers, light);
        } catch (RuntimeException e) {
            BuffBanners.LOGGER.debug("Could not draw {} on a banner", type, e);
            ENTITIES.put(type, Optional.empty());
        }
        pose.popPose();
    }

    private static Entity displayEntity(EntityType<?> type, Level level) {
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
                entity.setYRot(0.0F);
                entity.setXRot(0.0F);
                if (entity instanceof Mob mob) {
                    mob.setNoAi(true);
                }
                if (entity instanceof LivingEntity living) {
                    living.yBodyRot = living.yBodyRotO = 0.0F;
                    living.yHeadRot = living.yHeadRotO = 0.0F;
                }
                return Optional.of(entity);
            } catch (RuntimeException e) {
                BuffBanners.LOGGER.debug("Could not create {} for a banner", t, e);
                return Optional.empty();
            }
        }).orElse(null);
    }
}

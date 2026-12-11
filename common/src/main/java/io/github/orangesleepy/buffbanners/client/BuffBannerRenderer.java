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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Draws a flat picture of the banner's mob on the cloth. */
public class BuffBannerRenderer implements BlockEntityRenderer<BuffBannerBlockEntity> {
    /** Front of the trim layer, in pixels, for a banner facing north (see the block models). */
    private static final float STANDING_FRONT = 7.2F;
    private static final float WALL_FRONT = 13.7F;
    /**
     * Part of the cloth the mob must fit in, in pixels: inside the side borders and above the
     * notch at the bottom. Standing banner; the wall banner's cloth is 14 pixels lower.
     */
    private static final float AREA_WIDTH = 12.0F;
    private static final float AREA_BOTTOM = 9.0F;
    private static final float AREA_TOP = 25.0F;
    private static final float WALL_DROP = 14.0F;
    /** How much the mob is squashed front to back, so it lies flat on the cloth. */
    private static final float FLATTEN = 0.02F;
    private static final long GROUP_CYCLE_TICKS = 40;

    public BuffBannerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BuffBannerBlockEntity banner, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!BuffBannersConfig.get().renderMobEmblem || banner.getData() == null || banner.getLevel() == null) {
            return;
        }
        // Group banners show each of their mobs in turn.
        List<EntityType<?>> members = banner.getData().members();
        if (members.isEmpty()) {
            return;
        }
        EntityType<?> type = members.get((int) ((banner.getLevel().getGameTime() / GROUP_CYCLE_TICKS) % members.size()));
        Entity entity = DisplayEntities.get(type, banner.getLevel());
        if (entity == null) {
            return;
        }

        BlockState state = banner.getBlockState();
        boolean wall = state.getBlock() instanceof WallBuffBannerBlock;
        Direction facing = state.getValue(AbstractBuffBannerBlock.FACING);
        float front = (wall ? WALL_FRONT : STANDING_FRONT) / 16.0F;
        float drop = wall ? WALL_DROP : 0.0F;
        float areaCenterY = ((AREA_BOTTOM + AREA_TOP) / 2.0F - drop) / 16.0F;

        DisplayEntities.Bounds bounds = DisplayEntities.bounds(entity);
        float scale = Math.min((AREA_WIDTH / 16.0F) / bounds.centeredWidth(), ((AREA_TOP - AREA_BOTTOM) / 16.0F) / bounds.height());
        // After the half turn below, the back of the mob is its smallest z: put it just in front of the cloth.
        float z = front - 0.002F + bounds.minZ() * scale * FLATTEN;

        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.translate(0.5F, areaCenterY, z);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(scale, scale, scale * FLATTEN);
        pose.translate(0.0F, -bounds.centerY(), 0.0F);
        try {
            DisplayEntities.face(entity, 0.0F);
            EntityRenderer<? super Entity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
            renderer.render(entity, 0.0F, 0.0F, pose, buffers, light);
        } catch (RuntimeException e) {
            BuffBanners.LOGGER.debug("Could not draw {} on a banner", type, e);
            DisplayEntities.disable(type);
        }
        pose.popPose();
    }

    /** NeoForge: the banner spans the block above (standing) or below (wall), so don't cull it too early. */
    public AABB getRenderBoundingBox(BuffBannerBlockEntity banner) {
        BlockPos pos = banner.getBlockPos();
        return new AABB(pos).inflate(0.5, 1.0, 0.5);
    }
}

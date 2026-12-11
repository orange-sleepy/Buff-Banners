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
import net.minecraft.world.level.block.state.BlockState;

/** Draws a flat picture of the banner's mob on the cloth. */
public class BuffBannerRenderer implements BlockEntityRenderer<BuffBannerBlockEntity> {
    /** Front of the trim layer, in pixels, for a banner facing north (see the block models). */
    private static final float STANDING_FRONT = 7.2F;
    private static final float WALL_FRONT = 13.7F;
    /** How much the mob is squashed front to back, so it lies flat on the cloth. */
    private static final float FLATTEN = 0.02F;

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
        Entity entity = DisplayEntities.get(type, banner.getLevel());
        if (entity == null) {
            return;
        }

        BlockState state = banner.getBlockState();
        boolean wall = state.getBlock() instanceof WallBuffBannerBlock;
        Direction facing = state.getValue(AbstractBuffBannerBlock.FACING);
        float front = (wall ? WALL_FRONT : STANDING_FRONT) / 16.0F;
        float clothCenterY = (wall ? 1.0F : 15.0F) / 16.0F;

        float scale = Math.min(0.62F / Math.max(entity.getBbWidth(), 0.1F), 1.05F / Math.max(entity.getBbHeight(), 0.1F));
        float height = entity.getBbHeight() * scale;
        // Half the squashed depth of the mob, plus a hair, so its back touches the cloth.
        float halfDepth = Math.max(entity.getBbWidth(), 1.0F) * scale * FLATTEN * 0.5F + 0.002F;

        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        pose.translate(-0.5F, 0.0F, -0.5F);
        pose.translate(0.5F, clothCenterY - height / 2.0F, front - halfDepth);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        pose.scale(scale, scale, scale * FLATTEN);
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
}

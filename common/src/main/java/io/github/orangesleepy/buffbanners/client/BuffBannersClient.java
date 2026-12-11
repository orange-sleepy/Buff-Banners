package io.github.orangesleepy.buffbanners.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.orangesleepy.buffbanners.block.BuffBannerBlockEntity;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import io.github.orangesleepy.buffbanners.item.MobColors;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Client-side helpers shared by both loaders. */
public final class BuffBannersClient {
    private static final double EXTRA_VIEW_DISTANCE = 48.0;

    private BuffBannersClient() {
    }

    /** Called once by each loader's client entry point. */
    public static void init() {
        BuffBannerItem.SHIFT_DOWN = Screen::hasShiftDown;
    }

    // ---- Colors ----

    public static int blockColor(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        if (level == null || pos == null || tintIndex > 1) {
            return -1;
        }
        if (level.getBlockEntity(pos) instanceof BuffBannerBlockEntity banner && banner.getData() != null) {
            return MobColors.color(banner.getData(), tintIndex);
        }
        return -1;
    }

    public static int itemColor(ItemStack stack, int tintIndex) {
        BannerData data = stack.get(ModContent.BANNER_DATA);
        if (data == null || tintIndex > 1) {
            return -1;
        }
        return 0xFF000000 | MobColors.color(data, tintIndex);
    }

    // ---- Level on inventory slots ----

    /** Gold roman numeral in the top-left corner of the slot (the bottom-right one shows the stack count). */
    public static void drawItemLevel(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
        if (!stack.is(ModContent.BUFF_BANNER_ITEM)) {
            return;
        }
        BannerData data = stack.get(ModContent.BANNER_DATA);
        if (data == null || data.level() < 2) {
            return;
        }
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.drawString(font, BuffBannerItem.roman(data.level()), x, y, LEVEL_COLOR, true);
        graphics.pose().popPose();
    }

    public static final int LEVEL_COLOR = 0xFFFFD75E;

    // ---- Zone display ----

    /**
     * Draws the zone of each banner while the player holds a buff banner (all nearby zones)
     * or looks at one (that banner's zone). Call after translucent terrain.
     */
    public static void renderZones(Camera camera) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        boolean holding = player.getMainHandItem().is(ModContent.BUFF_BANNER_ITEM)
                || player.getOffhandItem().is(ModContent.BUFF_BANNER_ITEM);
        BuffBannerBlockEntity looked = lookedAtBanner(minecraft);
        if (!holding && looked == null) {
            return;
        }

        List<BuffBannerBlockEntity> banners = holding
                ? List.copyOf(BuffBannerBlockEntity.clientLoaded())
                : List.of(looked);

        Vec3 cam = camera.getPosition();
        PoseStack pose = new PoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        boolean drew = false;
        for (BuffBannerBlockEntity banner : banners) {
            if (banner.isRemoved() || banner.getLevel() != minecraft.level || banner.getData() == null) {
                continue;
            }
            AABB zone = banner.getZone();
            if (zone.inflate(EXTRA_VIEW_DISTANCE).contains(cam)) {
                drawZone(pose, lines, zone.move(-cam.x, -cam.y, -cam.z), MobColors.color(banner.getData(), 0));
                drew = true;
            }
        }
        if (drew) {
            buffers.endBatch(RenderType.lines());
        }
    }

    private static @Nullable BuffBannerBlockEntity lookedAtBanner(Minecraft minecraft) {
        HitResult hit = minecraft.hitResult;
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && minecraft.level.getBlockEntity(blockHit.getBlockPos()) instanceof BuffBannerBlockEntity banner) {
            return banner;
        }
        return null;
    }

    /** Bright outline on the edges plus a faint grid on each face. */
    private static void drawZone(PoseStack pose, VertexConsumer lines, AABB box, int rgb) {
        float r = brighten((rgb >> 16) & 0xFF);
        float g = brighten((rgb >> 8) & 0xFF);
        float b = brighten(rgb & 0xFF);
        PoseStack.Pose last = pose.last();
        float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
        float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;

        float grid = 0.22F;
        int step = Math.max(2, (int) Math.ceil(box.getXsize() / 16.0));
        for (float t = step; t < box.getXsize() - 0.01F; t += step) {
            float x = x0 + t;
            line(last, lines, x, y0, z0, x, y1, z0, r, g, b, grid);
            line(last, lines, x, y0, z1, x, y1, z1, r, g, b, grid);
            line(last, lines, x, y0, z0, x, y0, z1, r, g, b, grid);
            line(last, lines, x, y1, z0, x, y1, z1, r, g, b, grid);
        }
        for (float t = step; t < box.getZsize() - 0.01F; t += step) {
            float z = z0 + t;
            line(last, lines, x0, y0, z, x0, y1, z, r, g, b, grid);
            line(last, lines, x1, y0, z, x1, y1, z, r, g, b, grid);
            line(last, lines, x0, y0, z, x1, y0, z, r, g, b, grid);
            line(last, lines, x0, y1, z, x1, y1, z, r, g, b, grid);
        }
        for (float t = step; t < box.getYsize() - 0.01F; t += step) {
            float y = y0 + t;
            line(last, lines, x0, y, z0, x1, y, z0, r, g, b, grid);
            line(last, lines, x0, y, z1, x1, y, z1, r, g, b, grid);
            line(last, lines, x0, y, z0, x0, y, z1, r, g, b, grid);
            line(last, lines, x1, y, z0, x1, y, z1, r, g, b, grid);
        }

        float edge = 0.9F;
        line(last, lines, x0, y0, z0, x1, y0, z0, r, g, b, edge);
        line(last, lines, x0, y1, z0, x1, y1, z0, r, g, b, edge);
        line(last, lines, x0, y0, z1, x1, y0, z1, r, g, b, edge);
        line(last, lines, x0, y1, z1, x1, y1, z1, r, g, b, edge);
        line(last, lines, x0, y0, z0, x0, y1, z0, r, g, b, edge);
        line(last, lines, x1, y0, z0, x1, y1, z0, r, g, b, edge);
        line(last, lines, x0, y0, z1, x0, y1, z1, r, g, b, edge);
        line(last, lines, x1, y0, z1, x1, y1, z1, r, g, b, edge);
        line(last, lines, x0, y0, z0, x0, y0, z1, r, g, b, edge);
        line(last, lines, x1, y0, z0, x1, y0, z1, r, g, b, edge);
        line(last, lines, x0, y1, z0, x0, y1, z1, r, g, b, edge);
        line(last, lines, x1, y1, z0, x1, y1, z1, r, g, b, edge);
    }

    private static float brighten(int channel) {
        return (channel + (255 - channel) * 0.35F) / 255F;
    }

    private static void line(PoseStack.Pose pose, VertexConsumer consumer,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float g, float b, float a) {
        float nx = x1 - x0, ny = y1 - y0, nz = z1 - z0;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= length;
        ny /= length;
        nz /= length;
        consumer.addVertex(pose, x0, y0, z0).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
        consumer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
    }
}

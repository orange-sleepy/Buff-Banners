package io.github.orangesleepy.buffbanners.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.orangesleepy.buffbanners.block.AbstractBuffBannerBlock;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Client-side helpers shared by both loaders. */
public final class BuffBannersClient {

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
     * Draws banner zones. Call after translucent terrain.
     * <ul>
     *   <li>Looking at a placed banner: that banner's zone, with a grid.</li>
     *   <li>Holding a banner: the zones that already work against its mobs (same mob, or a group
     *       containing them), merged into one outline in its color, plus a lighter preview of the
     *       zone it would have where you are aiming.</li>
     * </ul>
     */
    public static void renderZones(Camera camera) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }
        BuffBannerBlockEntity looked = lookedAtBanner(minecraft);
        BannerData held = heldBanner(player);
        if ((looked == null || looked.getData() == null) && held == null) {
            return;
        }

        Vec3 cam = camera.getPosition();
        PoseStack pose = new PoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        if (looked != null && looked.getData() != null) {
            drawZone(pose, lines, looked.getZone().move(-cam.x, -cam.y, -cam.z), MobColors.color(looked.getData(), 0));
        } else {
            int rgb = MobColors.color(held, 0);
            ZoneOutline outline = relevantOutline(minecraft, held, cam);
            drawSegments(pose, lines, outline.grid, cam, rgb, GRID_ALPHA, GRID_RANGE);
            drawSegments(pose, lines, outline.edges, cam, rgb, EDGE_ALPHA, Double.MAX_VALUE);
            AABB preview = previewZone(minecraft, held);
            if (preview != null) {
                drawSegments(pose, lines, ZoneOutline.of(List.of(preview), GRID_STEP).edges, cam, 0xFFFFFF, PREVIEW_ALPHA,
                        Double.MAX_VALUE);
            }
        }
        buffers.endBatch(RenderType.lines());
    }

    private static final double GRID_STEP = 4.0;
    private static final float GRID_ALPHA = 0.22F;
    private static final float EDGE_ALPHA = 0.9F;
    private static final float PREVIEW_ALPHA = 0.55F;
    private static final double OUTLINE_RANGE = 128.0;
    /** The faint grid of merged zones is only drawn this close to the camera: big shapes stay readable. */
    private static final double GRID_RANGE = 32.0;

    private static List<AABB> cachedBoxes = List.of();
    private static ZoneOutline cachedOutline = ZoneOutline.of(List.of(), GRID_STEP);

    private static @Nullable BannerData heldBanner(LocalPlayer player) {
        for (ItemStack stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
            BannerData data = stack.is(ModContent.BUFF_BANNER_ITEM) ? stack.get(ModContent.BANNER_DATA) : null;
            if (data != null) {
                return data;
            }
        }
        return null;
    }

    /** Merged outline of nearby zones that work against any mob of {@code held}. Recomputed only when they change. */
    private static ZoneOutline relevantOutline(Minecraft minecraft, BannerData held, Vec3 cam) {
        List<EntityType<?>> mobs = held.members();
        List<AABB> boxes = new ArrayList<>();
        for (BuffBannerBlockEntity banner : BuffBannerBlockEntity.clientLoaded()) {
            BannerData data = banner.getData();
            if (data == null || banner.isRemoved() || banner.getLevel() != minecraft.level) {
                continue;
            }
            AABB zone = banner.getZone();
            if (zone.inflate(OUTLINE_RANGE).contains(cam) && mobs.stream().anyMatch(data::appliesTo)) {
                boxes.add(zone);
            }
        }
        boxes.sort(Comparator.<AABB>comparingDouble(box -> box.minX).thenComparingDouble(box -> box.minY)
                .thenComparingDouble(box -> box.minZ).thenComparingDouble(box -> box.maxX)
                .thenComparingDouble(box -> box.maxY).thenComparingDouble(box -> box.maxZ));
        if (!boxes.equals(cachedBoxes)) {
            cachedBoxes = boxes;
            cachedOutline = ZoneOutline.of(boxes, GRID_STEP);
        }
        return cachedOutline;
    }

    /** Zone the held banner would have if placed where the player is aiming, or null. */
    private static @Nullable AABB previewZone(Minecraft minecraft, BannerData held) {
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        BlockPos place = minecraft.level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
        if (!minecraft.level.getBlockState(place).canBeReplaced()) {
            return null;
        }
        return new AABB(place).inflate(held.radius());
    }

    private static void drawSegments(PoseStack pose, VertexConsumer lines, List<float[]> segments, Vec3 cam,
                                     int rgb, float alpha, double range) {
        double rangeSq = range * range;
        float r = brighten((rgb >> 16) & 0xFF);
        float g = brighten((rgb >> 8) & 0xFF);
        float b = brighten(rgb & 0xFF);
        float cx = (float) cam.x, cy = (float) cam.y, cz = (float) cam.z;
        PoseStack.Pose last = pose.last();
        for (float[] s : segments) {
            if (range < Double.MAX_VALUE && distanceSqToSegment(s, cam) > rangeSq) {
                continue;
            }
            line(last, lines, s[0] - cx, s[1] - cy, s[2] - cz, s[3] - cx, s[4] - cy, s[5] - cz, r, g, b, alpha);
        }
    }

    /** Squared distance from {@code point} to the closest point of a segment {x0, y0, z0, x1, y1, z1}. */
    private static double distanceSqToSegment(float[] s, Vec3 point) {
        double ux = s[3] - s[0], uy = s[4] - s[1], uz = s[5] - s[2];
        double lengthSq = ux * ux + uy * uy + uz * uz;
        double t = lengthSq == 0 ? 0 : ((point.x - s[0]) * ux + (point.y - s[1]) * uy + (point.z - s[2]) * uz) / lengthSq;
        t = Math.max(0, Math.min(1, t));
        double dx = s[0] + ux * t - point.x, dy = s[1] + uy * t - point.y, dz = s[2] + uz * t - point.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** The banner the player is aiming at, from either of its two blocks. */
    private static @Nullable BuffBannerBlockEntity lookedAtBanner(Minecraft minecraft) {
        if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
            if (state.getBlock() instanceof AbstractBuffBannerBlock block
                    && minecraft.level.getBlockEntity(block.mainPos(hit.getBlockPos(), state)) instanceof BuffBannerBlockEntity banner) {
                return banner;
            }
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

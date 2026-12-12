package io.github.orangesleepy.buffbanners.client;

import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The outside surface of several overlapping zones, as line segments: bright edges where the
 * surface bends, and a faint grid on its faces. Lines inside the merged shape are left out,
 * so many banners side by side read as one clean shape.
 *
 * <p>How: the boundaries of all boxes cut space into cells; a cell is inside if any box covers it.
 * A face lies between an inside and an outside cell. An edge runs along a cell line where the
 * four cells around it are not "flat" (1 or 3 inside, or 2 on opposite corners).
 */
public final class ZoneOutline {
    /** Segments as {x0, y0, z0, x1, y1, z1}, in world coordinates. */
    public final List<float[]> edges = new ArrayList<>();
    public final List<float[]> grid = new ArrayList<>();

    private final double[] xs;
    private final double[] ys;
    private final double[] zs;
    private final boolean[][][] inside;

    private ZoneOutline(List<AABB> boxes) {
        xs = bounds(boxes, 0);
        ys = bounds(boxes, 1);
        zs = bounds(boxes, 2);
        inside = new boolean[Math.max(0, xs.length - 1)][Math.max(0, ys.length - 1)][Math.max(0, zs.length - 1)];
        for (AABB box : boxes) {
            int x0 = Arrays.binarySearch(xs, box.minX), x1 = Arrays.binarySearch(xs, box.maxX);
            int y0 = Arrays.binarySearch(ys, box.minY), y1 = Arrays.binarySearch(ys, box.maxY);
            int z0 = Arrays.binarySearch(zs, box.minZ), z1 = Arrays.binarySearch(zs, box.maxZ);
            for (int i = x0; i < x1; i++) {
                for (int j = y0; j < y1; j++) {
                    for (int k = z0; k < z1; k++) {
                        inside[i][j][k] = true;
                    }
                }
            }
        }
    }

    public static ZoneOutline of(List<AABB> boxes, double gridStep) {
        ZoneOutline outline = new ZoneOutline(boxes);
        if (!boxes.isEmpty()) {
            outline.findEdges();
            outline.findGrid(gridStep);
        }
        return outline;
    }

    private static double[] bounds(List<AABB> boxes, int axis) {
        return boxes.stream()
                .flatMapToDouble(box -> switch (axis) {
                    case 0 -> java.util.stream.DoubleStream.of(box.minX, box.maxX);
                    case 1 -> java.util.stream.DoubleStream.of(box.minY, box.maxY);
                    default -> java.util.stream.DoubleStream.of(box.minZ, box.maxZ);
                })
                .distinct().sorted().toArray();
    }

    private boolean in(int i, int j, int k) {
        return i >= 0 && j >= 0 && k >= 0 && i < inside.length && j < inside[0].length && k < inside[0][0].length
                && inside[i][j][k];
    }

    /** Is the line between these four cells a bend of the surface? */
    private static boolean isEdge(boolean a, boolean b, boolean c, boolean d) {
        int count = (a ? 1 : 0) + (b ? 1 : 0) + (c ? 1 : 0) + (d ? 1 : 0);
        return count == 1 || count == 3 || (count == 2 && a == d);
    }

    private void findEdges() {
        int nx = xs.length - 1, ny = ys.length - 1, nz = zs.length - 1;
        // Along X: cells around the line at (y = ys[j], z = zs[k]).
        for (int j = 0; j <= ny; j++) {
            for (int k = 0; k <= nz; k++) {
                int start = -1;
                for (int i = 0; i <= nx; i++) {
                    boolean edge = i < nx && isEdge(in(i, j - 1, k - 1), in(i, j, k - 1), in(i, j - 1, k), in(i, j, k));
                    if (edge && start < 0) {
                        start = i;
                    } else if (!edge && start >= 0) {
                        edges.add(seg(xs[start], ys[j], zs[k], xs[i], ys[j], zs[k]));
                        start = -1;
                    }
                }
            }
        }
        // Along Y: cells around the line at (x = xs[i], z = zs[k]).
        for (int i = 0; i <= nx; i++) {
            for (int k = 0; k <= nz; k++) {
                int start = -1;
                for (int j = 0; j <= ny; j++) {
                    boolean edge = j < ny && isEdge(in(i - 1, j, k - 1), in(i, j, k - 1), in(i - 1, j, k), in(i, j, k));
                    if (edge && start < 0) {
                        start = j;
                    } else if (!edge && start >= 0) {
                        edges.add(seg(xs[i], ys[start], zs[k], xs[i], ys[j], zs[k]));
                        start = -1;
                    }
                }
            }
        }
        // Along Z: cells around the line at (x = xs[i], y = ys[j]).
        for (int i = 0; i <= nx; i++) {
            for (int j = 0; j <= ny; j++) {
                int start = -1;
                for (int k = 0; k <= nz; k++) {
                    boolean edge = k < nz && isEdge(in(i - 1, j - 1, k), in(i, j - 1, k), in(i - 1, j, k), in(i, j, k));
                    if (edge && start < 0) {
                        start = k;
                    } else if (!edge && start >= 0) {
                        edges.add(seg(xs[i], ys[j], zs[start], xs[i], ys[j], zs[k]));
                        start = -1;
                    }
                }
            }
        }
    }

    /** Grid lines on every outside face, at world coordinates that are multiples of {@code step}. */
    private void findGrid(double step) {
        int nx = xs.length - 1, ny = ys.length - 1, nz = zs.length - 1;
        for (int i = 0; i <= nx; i++) {
            for (int j = 0; j < ny; j++) {
                for (int k = 0; k < nz; k++) {
                    if (in(i - 1, j, k) != in(i, j, k)) {
                        double x = xs[i];
                        for (double z = first(zs[k], step); z < zs[k + 1]; z += step) {
                            grid.add(seg(x, ys[j], z, x, ys[j + 1], z));
                        }
                        for (double y = first(ys[j], step); y < ys[j + 1]; y += step) {
                            grid.add(seg(x, y, zs[k], x, y, zs[k + 1]));
                        }
                    }
                }
            }
        }
        for (int j = 0; j <= ny; j++) {
            for (int i = 0; i < nx; i++) {
                for (int k = 0; k < nz; k++) {
                    if (in(i, j - 1, k) != in(i, j, k)) {
                        double y = ys[j];
                        for (double x = first(xs[i], step); x < xs[i + 1]; x += step) {
                            grid.add(seg(x, y, zs[k], x, y, zs[k + 1]));
                        }
                        for (double z = first(zs[k], step); z < zs[k + 1]; z += step) {
                            grid.add(seg(xs[i], y, z, xs[i + 1], y, z));
                        }
                    }
                }
            }
        }
        for (int k = 0; k <= nz; k++) {
            for (int i = 0; i < nx; i++) {
                for (int j = 0; j < ny; j++) {
                    if (in(i, j, k - 1) != in(i, j, k)) {
                        double z = zs[k];
                        for (double x = first(xs[i], step); x < xs[i + 1]; x += step) {
                            grid.add(seg(x, ys[j], z, x, ys[j + 1], z));
                        }
                        for (double y = first(ys[j], step); y < ys[j + 1]; y += step) {
                            grid.add(seg(xs[i], y, z, xs[i + 1], y, z));
                        }
                    }
                }
            }
        }
    }

    /**
     * First multiple of {@code step} at or after {@code from}. Each face piece draws lines from its
     * start (included) to its end (excluded), so a line on a seam between two pieces is drawn once.
     */
    private static double first(double from, double step) {
        return Math.ceil(from / step) * step;
    }

    private static float[] seg(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new float[]{(float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1};
    }
}

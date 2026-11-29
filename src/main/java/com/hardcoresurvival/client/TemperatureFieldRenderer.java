package com.hardcoresurvival.client;

import com.hardcoresurvival.TemperatureField;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Tessellator;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;

/**
 * Debug 3D Temperature Field Visualiser.
 * Renders translucent tinted air blocks around the player using a continuous thermal colour gradient,
 * emphasizing 3D thermal pocket boundaries (heat sources, shade/shelter fronts, altitude strata, biome shifts)
 * while keeping uniform open air see-through.
 */
public final class TemperatureFieldRenderer {

    private static volatile boolean enabled = false;

    private static final int RADIUS_XZ = 10;
    private static final int RADIUS_Y = 6;
    private static final int SIZE_XZ = RADIUS_XZ * 2 + 1;
    private static final int SIZE_Y = RADIUS_Y * 2 + 1;
    private static final int TOTAL_VOXELS = SIZE_XZ * SIZE_Y * SIZE_XZ;

    private static final float[] cachedTemp = new float[TOTAL_VOXELS];
    private static final boolean[] cachedIsAir = new boolean[TOTAL_VOXELS];
    private static final double[] cachedGentle = new double[TOTAL_VOXELS];
    private static final double[] cachedIntense = new double[TOTAL_VOXELS];
    private static final double[] cachedBaseCol = new double[SIZE_XZ * SIZE_XZ];

    private static World cachedWorld = null;
    private static int cachedCenterX = Integer.MIN_VALUE;
    private static int cachedCenterY = Integer.MIN_VALUE;
    private static int cachedCenterZ = Integer.MIN_VALUE;
    private static long cachedRefreshTick = -100L;

    private TemperatureFieldRenderer() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void toggle() {
        enabled = !enabled;
        if (!enabled) {
            cachedWorld = null;
        }
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!enabled) {
            cachedWorld = null;
        }
    }

    private static int idx(int ix, int iy, int iz) {
        return (iy * SIZE_XZ + iz) * SIZE_XZ + ix;
    }

    private static void refreshFieldIfNeeded(World world, int cx, int cy, int cz) {
        long worldTime = world.getTime();
        boolean moved = (world != cachedWorld)
                || (cx != cachedCenterX)
                || (cy != cachedCenterY)
                || (cz != cachedCenterZ);
        if (!moved && Math.abs(worldTime - cachedRefreshTick) < 5L) {
            return;
        }

        cachedWorld = world;
        cachedCenterX = cx;
        cachedCenterY = cy;
        cachedCenterZ = cz;
        cachedRefreshTick = worldTime;

        for (int i = 0; i < TOTAL_VOXELS; i++) {
            cachedGentle[i] = 0.0;
            cachedIntense[i] = 0.0;
        }

        int minX = cx - RADIUS_XZ;
        int minY = cy - RADIUS_Y;
        int minZ = cz - RADIUS_XZ;

        // 1. Single pass over expanded volume to splat all local heat sources (radius 3 XZ, radius 2 Y)
        int scanMinX = minX - 3;
        int scanMaxX = cx + RADIUS_XZ + 3;
        int scanMinY = Math.max(0, minY - 2);
        int scanMaxY = Math.min(127, cy + RADIUS_Y + 2);
        int scanMinZ = minZ - 3;
        int scanMaxZ = cz + RADIUS_XZ + 3;

        for (int x = scanMinX; x <= scanMaxX; x++) {
            for (int z = scanMinZ; z <= scanMaxZ; z++) {
                for (int y = scanMinY; y <= scanMaxY; y++) {
                    int id = world.getBlockId(x, y, z);
                    if (id == 0) {
                        continue;
                    }
                    double g = 0.0;
                    double h = 0.0;
                    if (id == Block.LAVA.id || id == Block.FLOWING_LAVA.id) {
                        h = 0.45;
                    } else if (id == Block.FIRE.id) {
                        h = 0.35;
                    } else if (id == Block.LIT_FURNACE.id) {
                        g = 0.28;
                    } else if (id == Block.TORCH.id || id == Block.JACK_O_LANTERN.id) {
                        g = 0.18;
                    } else {
                        continue;
                    }

                    int sx0 = Math.max(0, (x - 3) - minX);
                    int sx1 = Math.min(SIZE_XZ - 1, (x + 3) - minX);
                    int sy0 = Math.max(0, (y - 2) - minY);
                    int sy1 = Math.min(SIZE_Y - 1, (y + 2) - minY);
                    int sz0 = Math.max(0, (z - 3) - minZ);
                    int sz1 = Math.min(SIZE_XZ - 1, (z + 3) - minZ);

                    for (int iy = sy0; iy <= sy1; iy++) {
                        for (int iz = sz0; iz <= sz1; iz++) {
                            int rowBase = (iy * SIZE_XZ + iz) * SIZE_XZ;
                            for (int ix = sx0; ix <= sx1; ix++) {
                                int k = rowBase + ix;
                                if (g > cachedGentle[k]) cachedGentle[k] = g;
                                if (h > cachedIntense[k]) cachedIntense[k] = h;
                            }
                        }
                    }
                }
            }
        }

        // 2. Batch-evaluate smooth biome + rainfall climate map ONCE for the entire XZ area,
        //    then combine with altitude, sky exposure, time of day, rain, and local heat sources.
        TemperatureField.sampleBaseAreaTemperature(world, minX, minZ, SIZE_XZ, SIZE_XZ, cachedBaseCol);

        long tod = Math.floorMod(worldTime, 24000L);
        boolean raining = world.isRaining();

        for (int ix = 0; ix < SIZE_XZ; ix++) {
            int wx = minX + ix;
            for (int iz = 0; iz < SIZE_XZ; iz++) {
                int wz = minZ + iz;
                double baseCol = cachedBaseCol[ix * SIZE_XZ + iz];
                for (int iy = 0; iy < SIZE_Y; iy++) {
                    int wy = minY + iy;
                    int k = idx(ix, iy, iz);
                    if (wy < 1 || wy > 126) {
                        cachedIsAir[k] = false;
                        cachedTemp[k] = 0.52f;
                        continue;
                    }
                    boolean isAir = isAirLike(world, wx, wy, wz);
                    cachedIsAir[k] = isAir;
                    if (isAir) {
                        boolean exposedToSky = world.hasSkyLight(wx, wy + 1, wz);
                        double t = TemperatureField.combineAmbient(
                                baseCol, wy, exposedToSky, tod, raining, false,
                                cachedGentle[k], cachedIntense[k]
                        );
                        cachedTemp[k] = (float) t;
                    } else {
                        cachedTemp[k] = -1.0f;
                    }
                }
            }
        }
    }

    /**
     * Treats pure air AND non-solid passable blocks (tall grass, flowers, saplings, torches, etc.)
     * as air-filled space so foliage isn't wrapped in solid-looking tinted shells.
     */
    private static boolean isAirLike(World world, int x, int y, int z) {
        int id = world.getBlockId(x, y, z);
        if (id == 0) {
            return true;
        }
        if (id < 0 || id >= Block.BLOCKS.length) {
            return false;
        }
        Block block = Block.BLOCKS[id];
        if (block == null) {
            return true;
        }
        if (block.material != null && block.material.isFluid()) {
            return false;
        }
        return !block.isOpaque() && !block.isFullCube() && block.getCollisionShape(world, x, y, z) == null;
    }

    public static void render(Minecraft mc, float tickDelta) {
        if (!enabled || mc == null || mc.world == null || mc.camera == null) {
            return;
        }

        LivingEntity camera = mc.camera;
        double camX = camera.lastTickX + (camera.x - camera.lastTickX) * (double) tickDelta;
        double camY = camera.lastTickY + (camera.y - camera.lastTickY) * (double) tickDelta;
        double camZ = camera.lastTickZ + (camera.z - camera.lastTickZ) * (double) tickDelta;

        int cx = MathHelper.floor(camX);
        int cy = MathHelper.floor(camY);
        int cz = MathHelper.floor(camZ);

        refreshFieldIfNeeded(mc.world, cx, cy, cz);

        int minX = cachedCenterX - RADIUS_XZ;
        int minY = cachedCenterY - RADIUS_Y;
        int minZ = cachedCenterZ - RADIUS_XZ;

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);

        Tessellator tess = Tessellator.INSTANCE;
        tess.startQuads();

        float[] rgb = new float[3];
        final double inset = 0.015;
        final double maxDist = RADIUS_XZ + 0.5;

        for (int iy = 0; iy < SIZE_Y; iy++) {
            int wy = minY + iy;
            double ry0 = wy - camY;
            double ry1 = ry0 + 1.0;

            for (int iz = 0; iz < SIZE_XZ; iz++) {
                int wz = minZ + iz;
                double rz0 = wz - camZ;
                double rz1 = rz0 + 1.0;

                for (int ix = 0; ix < SIZE_XZ; ix++) {
                    int k = idx(ix, iy, iz);
                    if (!cachedIsAir[k]) {
                        continue;
                    }
                    int wx = minX + ix;

                    // Skip the exact camera eye voxel so we never clip a quad right in front of the lens
                    if (wx == cx && wz == cz && (wy == cy || wy == cy - 1)) {
                        continue;
                    }

                    double dx = (wx + 0.5) - camX;
                    double dy = (wy + 0.5) - camY;
                    double dz = (wz + 0.5) - camZ;
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist > maxDist) {
                        continue;
                    }
                    float distFade = (dist > maxDist - 2.5)
                            ? (float) Math.max(0.0, (maxDist - dist) / 2.5)
                            : 1.0f;
                    if (distFade <= 0.02f) {
                        continue;
                    }

                    float temp = cachedTemp[k];
                    TemperatureField.temperatureToRgb(temp, rgb);
                    float r = rgb[0];
                    float g = rgb[1];
                    float b = rgb[2];

                    double rx0 = wx - camX;
                    double rx1 = rx0 + 1.0;

                    // Evaluate each of the 6 faces:
                    // - Adjacent solid block: translucent air tint hugging the surface
                    // - Adjacent air block with different temperature: vivid pocket boundary shell!
                    // - Uniform open air: sparse ultra-light translucent air slices so the air stays crystal-clear
                    boolean gridSliceX = ((wx & 3) == 0);
                    boolean gridSliceY = ((wy & 3) == 0);
                    boolean gridSliceZ = ((wz & 3) == 0);

                    // -Y (bottom)
                    float a = computeFaceAlpha(ix, iy - 1, iz, temp, gridSliceY, distFade, false);
                    if (a > 0.0f) {
                        double y = ry0 + inset;
                        tess.color(r, g, b, a);
                        tess.vertex(rx0 + inset, y, rz0 + inset);
                        tess.vertex(rx1 - inset, y, rz0 + inset);
                        tess.vertex(rx1 - inset, y, rz1 - inset);
                        tess.vertex(rx0 + inset, y, rz1 - inset);
                    }

                    // +Y (top)
                    a = computeFaceAlpha(ix, iy + 1, iz, temp, false, distFade, true);
                    if (a > 0.0f) {
                        double y = ry1 - inset;
                        tess.color(r, g, b, a);
                        tess.vertex(rx0 + inset, y, rz1 - inset);
                        tess.vertex(rx1 - inset, y, rz1 - inset);
                        tess.vertex(rx1 - inset, y, rz0 + inset);
                        tess.vertex(rx0 + inset, y, rz0 + inset);
                    }

                    // -X (west)
                    a = computeFaceAlpha(ix - 1, iy, iz, temp, gridSliceX, distFade, false);
                    if (a > 0.0f) {
                        double x = rx0 + inset;
                        tess.color(r, g, b, a);
                        tess.vertex(x, ry0 + inset, rz0 + inset);
                        tess.vertex(x, ry0 + inset, rz1 - inset);
                        tess.vertex(x, ry1 - inset, rz1 - inset);
                        tess.vertex(x, ry1 - inset, rz0 + inset);
                    }

                    // +X (east)
                    a = computeFaceAlpha(ix + 1, iy, iz, temp, false, distFade, true);
                    if (a > 0.0f) {
                        double x = rx1 - inset;
                        tess.color(r, g, b, a);
                        tess.vertex(x, ry0 + inset, rz1 - inset);
                        tess.vertex(x, ry0 + inset, rz0 + inset);
                        tess.vertex(x, ry1 - inset, rz0 + inset);
                        tess.vertex(x, ry1 - inset, rz1 - inset);
                    }

                    // -Z (north)
                    a = computeFaceAlpha(ix, iy, iz - 1, temp, gridSliceZ, distFade, false);
                    if (a > 0.0f) {
                        double z = rz0 + inset;
                        tess.color(r, g, b, a);
                        tess.vertex(rx1 - inset, ry0 + inset, z);
                        tess.vertex(rx0 + inset, ry0 + inset, z);
                        tess.vertex(rx0 + inset, ry1 - inset, z);
                        tess.vertex(rx1 - inset, ry1 - inset, z);
                    }

                    // +Z (south)
                    a = computeFaceAlpha(ix, iy, iz + 1, temp, false, distFade, true);
                    if (a > 0.0f) {
                        double z = rz1 - inset;
                        tess.color(r, g, b, a);
                        tess.vertex(rx0 + inset, ry0 + inset, z);
                        tess.vertex(rx1 - inset, ry0 + inset, z);
                        tess.vertex(rx1 - inset, ry1 - inset, z);
                        tess.vertex(rx0 + inset, ry1 - inset, z);
                    }
                }
            }
        }

        tess.draw();

        GL11.glDepthMask(true);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    /**
     * Computes translucency alpha for a face between this air voxel and neighbor (nx, ny, nz).
     * Returns 0 if the face should be culled to keep uniform open air see-through.
     */
    private static float computeFaceAlpha(int nx, int ny, int nz, float temp,
                                          boolean drawSparseSlice, float distFade, boolean positiveSide) {
        if (nx < 0 || nx >= SIZE_XZ || ny < 0 || ny >= SIZE_Y || nz < 0 || nz >= SIZE_XZ) {
            return 0.0f;
        }
        int nk = idx(nx, ny, nz);
        if (!cachedIsAir[nk]) {
            // Hugging a solid/non-air block: crisp translucent tint showing local air temperature
            return 0.17f * distFade;
        }

        float diff = Math.abs(temp - cachedTemp[nk]);
        if (diff >= 0.012f) {
            // Thermal pocket boundary! Draw on the warmer or more extreme side so shared pocket walls
            // never double-stack while standing out clearly in 3D space.
            float myExtremity = Math.abs(temp - 0.525f);
            float otherExtremity = Math.abs(cachedTemp[nk] - 0.525f);
            boolean drawThisSide = (myExtremity > otherExtremity)
                    || (myExtremity == otherExtremity && positiveSide);
            if (!drawThisSide) {
                return 0.0f;
            }
            float pocketAlpha = Math.min(0.32f, 0.14f + diff * 0.65f);
            return pocketAlpha * distFade;
        }

        // Uniform open air: ultra-light spaced lattice planes so air stays transparent & readable
        if (drawSparseSlice) {
            return 0.045f * distFade;
        }
        return 0.0f;
    }
}

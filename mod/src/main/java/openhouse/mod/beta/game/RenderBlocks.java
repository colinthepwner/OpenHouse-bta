package openhouse.mod.beta.game;

import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;
import openhouse.mod.beta.SWorld;
import openhouse.mod.beta.client.Brush;
import openhouse.mod.beta.client.GL11;
import openhouse.mod.beta.ml.BaseMod;
import openhouse.mod.beta.ml.ModLoader;

public class RenderBlocks {
    public WorldSource blockAccess;
    public int overrideBlockTexture = -1;
    public boolean flipTexture, renderAllFaces;
    public static boolean fancyGrass = true;

    public static boolean cfgGrassFix = true;
    public boolean field_81 = true;
    public int field_86, field_87, field_88, field_89, field_90, field_91;
    public boolean enableAO;
    public int field_55 = 1;
    public float lightValueOwn, aoLightValueXNeg, aoLightValueYNeg, aoLightValueZNeg, aoLightValueXPos, aoLightValueYPos, aoLightValueZPos;
    public float colorRedTopLeft, colorRedBottomLeft, colorRedBottomRight, colorRedTopRight;
    public float colorGreenTopLeft, colorGreenBottomLeft, colorGreenBottomRight, colorGreenTopRight;
    public float colorBlueTopLeft, colorBlueBottomLeft, colorBlueBottomRight, colorBlueTopRight;

    public RenderBlocks(WorldSource w) { blockAccess = w; }
    public RenderBlocks() { }

    public static final float[] SHADE = { 0.5f, 1f, 0.8f, 0.8f, 0.6f, 0.6f };
    public static final int[] DX = { 0, 0, 0, 0, -1, 1 }, DY = { -1, 1, 0, 0, 0, 0 }, DZ = { 0, 0, -1, 1, 0, 0 };

    public int tu, tv;
    void slot(int tex) {
        if (overrideBlockTexture >= 0) tex = overrideBlockTexture;
        tu = (tex & 15) << 4; tv = tex & 240;
        Tessellator.instance.page = tex >> 8;
    }
    void v(double x, double y, double z, double u, double v) { Tessellator.instance.addVertexWithUV(x, y, z, (tu + u) / 256.0, (tv + v) / 256.0); }
    public static final double E = 15.99;

    float bright(Block b, int x, int y, int z) { return b.getBlockBrightness(blockAccess, x, y, z); }
    float glow(Block b, int x, int y, int z) { float f = bright(b, x, y, z); return Block.lightValue[b.blockID] > 0 ? 1f : f; }
    static void col(float f) { Tessellator.instance.setColorOpaque_F(f, f, f); }
    int meta(int x, int y, int z) { return SWorld.getBlockMetadata(blockAccess, x, y, z); }
    boolean cube(int x, int y, int z) { return SWorld.isBlockNormalCube(blockAccess, x, y, z); }
    int id(int x, int y, int z) { return SWorld.getBlockId(blockAccess, x, y, z); }
    boolean shows(Block b, int x, int y, int z, int side) { return renderAllFaces || b.shouldSideBeRendered(blockAccess, x + DX[side], y + DY[side], z + DZ[side], side); }

    public void renderBlockUsingTexture(Block b, int x, int y, int z, int tex) {
        overrideBlockTexture = tex;
        try { renderBlockByRenderType(b, x, y, z); } finally { overrideBlockTexture = -1; }
    }
    public void method_49(Block b, int x, int y, int z) {
        renderAllFaces = true;
        try { renderBlockByRenderType(b, x, y, z); } finally { renderAllFaces = false; }
    }

    public boolean renderBlockByRenderType(Block b, int x, int y, int z) {
        if (b.view && Brush.chunk()) return Brush.vanilla(this, b, x, y, z);
        int t = b.getRenderType();
        b.setBlockBoundsBasedOnState(blockAccess, x, y, z);
        switch (t) {
            case 0: return renderStandardBlock(b, x, y, z);
            case 1: return renderBlockReed(b, x, y, z);
            case 2: return renderBlockTorch(b, x, y, z);
            case 3: return renderBlockFire(b, x, y, z);
            case 4: return renderBlockFluids(b, x, y, z);
            case 5: return renderBlockRedstoneWire(b, x, y, z);
            case 6: return renderBlockCrops(b, x, y, z);
            case 7: return renderBlockDoor(b, x, y, z);
            case 8: return renderBlockLadder(b, x, y, z);
            case 9: return renderBlockMinecartTrack(b, x, y, z);
            case 10: return renderBlockStairs(b, x, y, z);
            case 11: return renderBlockFence(b, x, y, z);
            case 12: return renderBlockLever(b, x, y, z);
            case 13: return renderBlockCactus(b, x, y, z);
            case 14: return renderBlockBed(b, x, y, z);
            case 15: return renderBlockRepeater(b, x, y, z);
            case 16: return method_59(b, x, y, z, false);
            case 17: return method_64(b, x, y, z, true);
        }
        BaseMod m = ModLoader.model_owner(t);
        return m != null && m.RenderWorldBlock(this, blockAccess, x, y, z, b, t);
    }

    public boolean renderStandardBlock(Block b, int x, int y, int z) {
        int c = b.colorMultiplier(blockAccess, x, y, z);
        return renderStandardBlockWithAmbientOcclusion(b, x, y, z, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
    }
    public boolean renderStandardBlockWithAmbientOcclusion(Block b, int x, int y, int z, float r, float g, float bl) {
        if (Brush.chunk() && Brush.on_terrain()) return Brush.box(this, b, x, y, z, r, g, bl);
        return renderStandardBlockWithColorMultiplier(b, x, y, z, r, g, bl);
    }
    public boolean renderStandardBlockWithColorMultiplier(Block b, int x, int y, int z, float r, float g, float bl) { enableAO = false; return box(b, x, y, z, r, g, bl, 0f); }
    public boolean renderBlockCactus(Block b, int x, int y, int z) {
        int c = b.colorMultiplier(blockAccess, x, y, z);
        return method_63(b, x, y, z, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
    }
    public boolean method_63(Block b, int x, int y, int z, float r, float g, float bl) { return box(b, x, y, z, r, g, bl, 0.0625f); }

    static double in(Block b, int side) {
        switch (side) {
            case 0: return 0;
            case 1: return b.blockMaterial.getIsLiquid() ? 0 : Math.abs(1 - b.maxY);
            case 2: return b.minZ; case 3: return 1 - b.maxZ; case 4: return b.minX; default: return 1 - b.maxX;
        }
    }
    float side_light(Block b, int x, int y, int z, int s) { return in(b, s) > 0 ? bright(b, x, y, z) : bright(b, x + DX[s], y + DY[s], z + DZ[s]); }

    boolean box(Block b, int x, int y, int z, float r, float g, float bl, float pull) {
        Tessellator t = Tessellator.instance;
        boolean any = false;
        for (int s = 0; s < 6; s++) {
            if (!shows(b, x, y, z, s)) continue;
            float f = side_light(b, x, y, z, s) * SHADE[s];
            boolean tint = s == 1 || b != Block.grass;
            t.setColorOpaque_F(tint ? r * f : f, tint ? g * f : f, tint ? bl * f : f);
            float dx = s > 1 ? -DX[s] * pull : 0, dz = s > 1 ? -DZ[s] * pull : 0;
            face(s, b, x + dx, y, z + dz, b.getBlockTexture(blockAccess, x, y, z, s));
            any = true;
        }
        return any;
    }

    public void renderBottomFace(Block b, double x, double y, double z, int tex) { face(0, b, x, y, z, tex); }
    public void renderTopFace(Block b, double x, double y, double z, int tex) { face(1, b, x, y, z, tex); }
    public void renderEastFace(Block b, double x, double y, double z, int tex) { face(2, b, x, y, z, tex); }
    public void renderWestFace(Block b, double x, double y, double z, int tex) { face(3, b, x, y, z, tex); }
    public void renderNorthFace(Block b, double x, double y, double z, int tex) { face(4, b, x, y, z, tex); }
    public void renderSouthFace(Block b, double x, double y, double z, int tex) { face(5, b, x, y, z, tex); }

    void face(int side, Block b, double x, double y, double z, int tex) {
        slot(tex);
        boolean flat = side < 2;
        double a0 = (side < 4 ? b.minX : b.minZ) * 16, a1 = (side < 4 ? b.maxX : b.maxZ) * 16;
        double h0 = (flat ? b.minZ : b.minY) * 16, h1 = (flat ? b.maxZ : b.maxY) * 16;
        int turn = side == 0 ? field_91 : side == 1 ? field_90 : side == 2 ? field_86 : side == 3 ? field_87 : side == 4 ? field_89 : field_88;

        double au, av, bu, bv, cu, cv, du, dv;

        boolean back = side == 0 || side == 2 || side == 5;
        if (turn == 1 || turn == 2) {
            boolean swap = !flat && back;
            if ((turn == 2) == back) {
                double q0 = 16 - (swap ? a0 : a1), q1 = 16 - (swap ? a1 : a0);
                au = h0; av = q1; bu = h0; bv = q0; cu = h1; cv = q1; du = h1; dv = q0;
            } else {
                double p0 = 16 - h1, p1 = 16 - h0, q0 = swap ? a1 : a0, q1 = swap ? a0 : a1;
                au = p1; av = q0; bu = p1; bv = q1; cu = p0; cv = q0; du = p0; dv = q1;
            }
        } else {
            double u0, u1, v0, v1;
            if (turn == 3) {
                u0 = 16 - a0; u1 = 16 - a1 - 0.01;
                if (flat) { v0 = 16 - h0; v1 = 16 - h1 - 0.01; } else { v0 = h1; v1 = h0 - 0.01; }
            } else {
                u0 = a0; u1 = a1 - 0.01;
                if (flat) { v0 = h0; v1 = h1 - 0.01; } else { v0 = 16 - h1; v1 = 16 - h0 - 0.01; }
                if (flipTexture && !flat) { double k = u0; u0 = u1; u1 = k; }
                if (a0 < 0 || a1 > 16) { u0 = 0; u1 = E; }
                if (h0 < 0 || h1 > 16) { v0 = 0; v1 = E; }
            }
            au = cu = u0; bu = du = u1; av = bv = v0; cv = dv = v1;
        }
        double x0 = x + b.minX, x1 = x + b.maxX, y0 = y + b.minY, y1 = y + b.maxY, z0 = z + b.minZ, z1 = z + b.maxZ;
        switch (side) {
            case 0: ao(0); v(x0, y0, z1, cu, cv); ao(1); v(x0, y0, z0, au, av); ao(2); v(x1, y0, z0, bu, bv); ao(3); v(x1, y0, z1, du, dv); break;
            case 1: ao(0); v(x1, y1, z1, du, dv); ao(1); v(x1, y1, z0, bu, bv); ao(2); v(x0, y1, z0, au, av); ao(3); v(x0, y1, z1, cu, cv); break;
            case 2: ao(0); v(x0, y1, z0, bu, bv); ao(1); v(x1, y1, z0, au, av); ao(2); v(x1, y0, z0, cu, cv); ao(3); v(x0, y0, z0, du, dv); break;
            case 3: ao(0); v(x0, y1, z1, au, av); ao(1); v(x0, y0, z1, cu, cv); ao(2); v(x1, y0, z1, du, dv); ao(3); v(x1, y1, z1, bu, bv); break;
            case 4: ao(0); v(x0, y1, z1, bu, bv); ao(1); v(x0, y1, z0, au, av); ao(2); v(x0, y0, z0, cu, cv); ao(3); v(x0, y0, z1, du, dv); break;
            default: ao(0); v(x1, y0, z1, cu, cv); ao(1); v(x1, y0, z0, du, dv); ao(2); v(x1, y1, z0, bu, bv); ao(3); v(x1, y1, z1, au, av);
        }
    }

    void ao(int k) {
        if (!enableAO) return;
        Tessellator t = Tessellator.instance;
        if (k == 0) t.setColorOpaque_F(colorRedTopLeft, colorGreenTopLeft, colorBlueTopLeft);
        else if (k == 1) t.setColorOpaque_F(colorRedBottomLeft, colorGreenBottomLeft, colorBlueBottomLeft);
        else if (k == 2) t.setColorOpaque_F(colorRedBottomRight, colorGreenBottomRight, colorBlueBottomRight);
        else t.setColorOpaque_F(colorRedTopRight, colorGreenTopRight, colorBlueTopRight);
    }

    public boolean renderBlockStairs(Block b, int x, int y, int z) {
        int m = meta(x, y, z) & 3;
        float lo = m == 0 || m == 2 ? 0.5f : 1f;
        boolean ew = m < 2;
        b.setBlockBounds(0f, 0f, 0f, ew ? 0.5f : 1f, lo, ew ? 1f : 0.5f);
        renderStandardBlock(b, x, y, z);
        b.setBlockBounds(ew ? 0.5f : 0f, 0f, ew ? 0f : 0.5f, 1f, 1.5f - lo, 1f);
        renderStandardBlock(b, x, y, z);
        b.setBlockBounds(0f, 0f, 0f, 1f, 1f, 1f);
        return true;
    }
    public boolean renderBlockFence(Block b, int x, int y, int z) {
        b.setBlockBounds(0.375f, 0f, 0.375f, 0.625f, 1f, 0.625f);
        renderStandardBlock(b, x, y, z);
        boolean w = id(x - 1, y, z) == b.blockID, e = id(x + 1, y, z) == b.blockID, n = id(x, y, z - 1) == b.blockID, s = id(x, y, z + 1) == b.blockID;
        boolean along_x = w || e, along_z = n || s;
        if (!along_x && !along_z) along_x = true;
        float a = 0.4375f, c = 0.5625f;
        for (int i = 0; i < 2; i++) {
            float lo = i == 0 ? 0.75f : 0.375f, hi = i == 0 ? 0.9375f : 0.5625f;
            if (along_x) { b.setBlockBounds(w ? 0f : a, lo, a, e ? 1f : c, hi, c); renderStandardBlock(b, x, y, z); }
            if (along_z) { b.setBlockBounds(a, lo, n ? 0f : a, c, hi, s ? 1f : c); renderStandardBlock(b, x, y, z); }
        }
        b.setBlockBounds(0f, 0f, 0f, 1f, 1f, 1f);
        return true;
    }
    public boolean renderBlockDoor(Block b, int x, int y, int z) {
        for (int s = 0; s < 6; s++) {
            boolean own = (s == 0 ? b.minY : in(b, s)) > 0;
            col(SHADE[s] * (own ? glow(b, x, y, z) : glow(b, x + DX[s], y + DY[s], z + DZ[s])));
            int tex = b.getBlockTexture(blockAccess, x, y, z, s);

            flipTexture = tex < 0;
            face(s, b, x, y, z, Math.abs(tex));
            flipTexture = false;
        }
        return true;
    }
    public static final int[] BED_END = { 3, 4, 2, 5 }, OPPOSITE = { 2, 3, 0, 1 };

    public static final double[][][] BED_TOP = {
        {{E, E}, {0, E}, {0, 0}, {E, 0}}, {{0, E}, {0, 0}, {E, 0}, {E, E}}, {{0, 0}, {E, 0}, {E, E}, {0, E}}, {{E, 0}, {E, E}, {0, E}, {0, 0}} };
    public boolean renderBlockBed(Block b, int x, int y, int z) {
        int m = meta(x, y, z), dir = m & 3;
        col(0.5f * bright(b, x, y, z));
        slot(b.getBlockTexture(blockAccess, x, y, z, 0));
        double x0 = x + b.minX, x1 = x + b.maxX, z0 = z + b.minZ, z1 = z + b.maxZ, y0 = y + b.minY + 0.1875, y1 = y + b.maxY;
        v(x0, y0, z1, 0, E); v(x0, y0, z0, 0, 0); v(x1, y0, z0, E, 0); v(x1, y0, z1, E, E);
        col(bright(b, x, y + 1, z));
        slot(b.getBlockTexture(blockAccess, x, y, z, 1));
        double[][] uv = BED_TOP[dir];
        v(x1, y1, z1, uv[0][0], uv[0][1]); v(x1, y1, z0, uv[1][0], uv[1][1]); v(x0, y1, z0, uv[2][0], uv[2][1]); v(x0, y1, z1, uv[3][0], uv[3][1]);
        int skip = (m & 8) != 0 ? BED_END[OPPOSITE[dir]] : BED_END[dir];
        int flip = dir == 0 ? 5 : dir == 1 ? 3 : dir == 3 ? 2 : 4;
        for (int s = 2; s < 6; s++) {
            if (s == skip || !shows(b, x, y, z, s)) continue;
            col(SHADE[s] * side_light(b, x, y, z, s));
            flipTexture = flip == s;
            face(s, b, x, y, z, b.getBlockTexture(blockAccess, x, y, z, s));
        }
        flipTexture = false;
        return true;
    }

    void turn(int dir) {
        if (dir == 0) field_86 = field_87 = field_88 = field_89 = 3;
        else if (dir == 2) { field_88 = 1; field_89 = 2; }
        else if (dir == 3) { field_88 = 2; field_89 = 1; field_90 = field_91 = 3; }
        else if (dir == 4) { field_86 = 1; field_87 = 2; field_90 = 2; field_91 = 1; }
        else if (dir == 5) { field_86 = 2; field_87 = 1; field_90 = 1; field_91 = 2; }
    }
    void unturn() { field_86 = field_87 = field_88 = field_89 = field_90 = field_91 = 0; }

    public void method_66(Block b, int x, int y, int z) { renderAllFaces = true; method_59(b, x, y, z, true); renderAllFaces = false; }
    public boolean method_59(Block b, int x, int y, int z, boolean out) {
        int m = meta(x, y, z), dir = m & 7;
        turn(dir);
        boolean open = out || (m & 8) != 0;
        if (open) b.setBlockBounds(dir == 4 ? 0.25f : 0f, dir == 0 ? 0.25f : 0f, dir == 2 ? 0.25f : 0f, dir == 5 ? 0.75f : 1f, dir == 1 ? 0.75f : 1f, dir == 3 ? 0.75f : 1f);
        renderStandardBlock(b, x, y, z);
        unturn();
        if (open) b.setBlockBounds(0f, 0f, 0f, 1f, 1f, 1f);
        return true;
    }
    public void method_52(Block b, int x, int y, int z, boolean full) { renderAllFaces = true; method_64(b, x, y, z, full); renderAllFaces = false; }
    public static final double[][] ROD = {{0.375, 0.625}, {0.625, 0.625}, {0.625, 0.375}, {0.375, 0.375}};
    public boolean method_64(Block b, int x, int y, int z, boolean full) {
        int dir = Math.min(meta(x, y, z) & 7, 5);
        turn(dir);
        b.setBlockBounds(dir == 5 ? 0.75f : 0f, dir == 1 ? 0.75f : 0f, dir == 3 ? 0.75f : 0f, dir == 4 ? 0.25f : 1f, dir == 0 ? 0.25f : 1f, dir == 2 ? 0.25f : 1f);
        renderStandardBlock(b, x, y, z);
        unturn();
        b.setBlockBounds(0f, 0f, 0f, 1f, 1f, 1f);
        float l = bright(b, x, y, z);
        double len = full ? 1 : 0.5, px = (full ? 16 : 8) - 0.01, a = (dir & 1) == 0 ? 0.25 : 0.75 - len, e = a + len;
        slot(108);
        for (int i = 0; i < 4; i++) {
            double[] p = ROD[i], q = ROD[i + 1 & 3];
            col(l * (dir < 2 ? (i & 1) == 0 ? 0.8f : 0.6f : i == 0 ? 1f : i == 2 ? 0.5f : 0.6f));
            rod(dir, x, y, z, p, e, px, 0); rod(dir, x, y, z, p, a, 0, 0); rod(dir, x, y, z, q, a, 0, 3.99); rod(dir, x, y, z, q, e, px, 3.99);

            rod(dir, x, y, z, q, e, px, 3.99); rod(dir, x, y, z, q, a, 0, 3.99); rod(dir, x, y, z, p, a, 0, 0); rod(dir, x, y, z, p, e, px, 0);
        }
        return true;
    }
    void rod(int dir, int x, int y, int z, double[] p, double along, double u, double w) {
        if (dir < 2) v(x + p[0], y + along, z + p[1], u, w);
        else if (dir < 4) v(x + p[0], y + p[1], z + along, u, w);
        else v(x + along, y + p[1], z + p[0], u, w);
    }

    public boolean renderBlockReed(Block b, int x, int y, int z) {
        float f = bright(b, x, y, z);
        int c = b.colorMultiplier(blockAccess, x, y, z);
        Tessellator.instance.setColorOpaque_F(f * (c >> 16 & 255) / 255f, f * (c >> 8 & 255) / 255f, f * (c & 255) / 255f);
        double dx = x, dy = y, dz = z;
        if (b == Block.tallGrass) {
            long k = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
            k = k * k * 42317861L + k * 11L;
            dx += ((k >> 16 & 15L) / 15.0 - 0.5) * 0.5;
            dy += ((k >> 20 & 15L) / 15.0 - 1.0) * 0.2;
            dz += ((k >> 24 & 15L) / 15.0 - 0.5) * 0.5;
        }
        renderCrossedSquares(b, meta(x, y, z), dx, dy, dz);
        return true;
    }
    public boolean renderBlockCrops(Block b, int x, int y, int z) {
        col(bright(b, x, y, z));
        method_56(b, meta(x, y, z), x, y - 0.0625, z);
        return true;
    }

    void upright(double xa, double za, double xb, double zb, double y) {
        v(xa, y + 1, za, 0, 0); v(xa, y, za, 0, E); v(xb, y, zb, E, E); v(xb, y + 1, zb, E, 0);
        v(xb, y + 1, zb, 0, 0); v(xb, y, zb, 0, E); v(xa, y, za, E, E); v(xa, y + 1, za, E, 0);
    }
    public void renderCrossedSquares(Block b, int meta, double x, double y, double z) {
        slot(b.getBlockTextureFromSideAndMetadata(0, meta));
        upright(x + 0.05, z + 0.05, x + 0.95, z + 0.95, y);
        upright(x + 0.05, z + 0.95, x + 0.95, z + 0.05, y);
    }
    public void method_56(Block b, int meta, double x, double y, double z) {
        slot(b.getBlockTextureFromSideAndMetadata(0, meta));
        upright(x + 0.25, z, x + 0.25, z + 1, y);
        upright(x + 0.75, z + 1, x + 0.75, z, y);
        upright(x, z + 0.25, x + 1, z + 0.25, y);
        upright(x + 1, z + 0.75, x, z + 0.75, y);
    }

    public boolean renderBlockTorch(Block b, int x, int y, int z) {
        int m = meta(x, y, z);
        col(glow(b, x, y, z));
        double lean = 0.4, off = 0.1, up = 0.2;
        if (m == 1) renderTorchAtAngle(b, x - off, y + up, z, -lean, 0);
        else if (m == 2) renderTorchAtAngle(b, x + off, y + up, z, lean, 0);
        else if (m == 3) renderTorchAtAngle(b, x, y + up, z - off, 0, -lean);
        else if (m == 4) renderTorchAtAngle(b, x, y + up, z + off, 0, lean);
        else renderTorchAtAngle(b, x, y, z, 0, 0);
        return true;
    }
    public void renderTorchAtAngle(Block b, double x, double y, double z, double lx, double lz) {
        slot(b.getBlockTextureFromSide(0));
        x += 0.5; z += 0.5;
        double x0 = x - 0.5, x1 = x + 0.5, z0 = z - 0.5, z1 = z + 0.5, w = 0.0625, h = 0.625, tx = x + lx * (1 - h), tz = z + lz * (1 - h);
        v(tx - w, y + h, tz - w, 7, 6); v(tx - w, y + h, tz + w, 7, 8); v(tx + w, y + h, tz + w, 9, 8); v(tx + w, y + h, tz - w, 9, 6);
        v(x - w, y + 1, z0, 0, 0); v(x - w + lx, y, z0 + lz, 0, E); v(x - w + lx, y, z1 + lz, E, E); v(x - w, y + 1, z1, E, 0);
        v(x + w, y + 1, z1, 0, 0); v(x + lx + w, y, z1 + lz, 0, E); v(x + lx + w, y, z0 + lz, E, E); v(x + w, y + 1, z0, E, 0);
        v(x0, y + 1, z + w, 0, 0); v(x0 + lx, y, z + w + lz, 0, E); v(x1 + lx, y, z + w + lz, E, E); v(x1, y + 1, z + w, E, 0);
        v(x1, y + 1, z - w, 0, 0); v(x1 + lx, y, z - w + lz, 0, E); v(x0 + lx, y, z - w + lz, E, E); v(x0, y + 1, z - w, E, 0);
    }

    public static final double[] DELAY = { -0.0625, 0.0625, 0.1875, 0.3125 };
    public static final int[] RX = { 0, -1, 0, 1 }, RZ = { 1, 0, -1, 0 };
    public static final double[][] ROUND = {{0, 0}, {0, E}, {E, E}, {E, 0}};
    public boolean renderBlockRepeater(Block b, int x, int y, int z) {
        int m = meta(x, y, z), dir = m & 3;
        renderStandardBlock(b, x, y, z);
        float f = bright(b, x, y, z);
        col(Block.lightValue[b.blockID] > 0 ? (f + 1f) * 0.5f : f);
        double d = DELAY[(m & 12) >> 2], k = -0.3125;
        renderTorchAtAngle(b, x + RX[dir] * d, y - 0.1875, z + RZ[dir] * d, 0, 0);
        renderTorchAtAngle(b, x + RX[dir] * k, y - 0.1875, z + RZ[dir] * k, 0, 0);
        slot(b.getBlockTextureFromSide(1));
        double t = y + 0.125;
        double[] p = ROUND[dir], q = ROUND[dir + 1 & 3], r = ROUND[dir + 2 & 3], s = ROUND[dir + 3 & 3];
        v(x, t, z, p[0], p[1]); v(x, t, z + 1, q[0], q[1]); v(x + 1, t, z + 1, r[0], r[1]); v(x + 1, t, z, s[0], s[1]);
        return true;
    }

    static void turn_x(double[] q, double a) { double c = Math.cos(a), s = Math.sin(a), y = q[1] * c + q[2] * s, z = q[2] * c - q[1] * s; q[1] = y; q[2] = z; }
    static void turn_y(double[] q, double a) { double c = Math.cos(a), s = Math.sin(a), x = q[0] * c + q[2] * s, z = q[2] * c - q[0] * s; q[0] = x; q[2] = z; }
    public static final int[][] STICK = {{0, 1, 2, 3}, {7, 6, 5, 4}, {1, 0, 4, 5}, {2, 1, 5, 6}, {3, 2, 6, 7}, {0, 3, 7, 4}};
    public boolean renderBlockLever(Block b, int x, int y, int z) {
        int m = meta(x, y, z), at = m & 7;
        boolean on = (m & 8) > 0, mine = overrideBlockTexture < 0;
        if (mine) overrideBlockTexture = Block.cobblestone.blockIndexInTexture;
        float l = 0.25f, w = 0.1875f;
        if (at == 5) b.setBlockBounds(0.5f - w, 0f, 0.5f - l, 0.5f + w, w, 0.5f + l);
        else if (at == 6) b.setBlockBounds(0.5f - l, 0f, 0.5f - w, 0.5f + l, w, 0.5f + w);
        else if (at == 4) b.setBlockBounds(0.5f - w, 0.5f - l, 1f - w, 0.5f + w, 0.5f + l, 1f);
        else if (at == 3) b.setBlockBounds(0.5f - w, 0.5f - l, 0f, 0.5f + w, 0.5f + l, w);
        else if (at == 2) b.setBlockBounds(1f - w, 0.5f - l, 0.5f - w, 1f, 0.5f + l, 0.5f + w);
        else if (at == 1) b.setBlockBounds(0f, 0.5f - l, 0.5f - w, w, 0.5f + l, 0.5f + w);
        renderStandardBlock(b, x, y, z);
        if (mine) overrideBlockTexture = -1;
        col(glow(b, x, y, z));
        slot(b.getBlockTextureFromSide(0));
        double r = 0.0625, h = 0.625;
        double[][] p = {{-r, 0, -r}, {r, 0, -r}, {r, 0, r}, {-r, 0, r}, {-r, h, -r}, {r, h, -r}, {r, h, r}, {-r, h, r}};
        for (double[] q : p) {
            q[2] += on ? -0.0625 : 0.0625;
            turn_x(q, (on ? 2 : -2) * Math.PI / 9);
            if (at == 6) turn_y(q, Math.PI / 2);
            if (at < 5) {
                q[1] -= 0.375;
                turn_x(q, Math.PI / 2);
                turn_y(q, at == 3 ? Math.PI : at == 2 ? Math.PI / 2 : at == 1 ? -Math.PI / 2 : 0);
                q[1] += 0.375;
            }
            q[0] += x + 0.5; q[1] += y + 0.125; q[2] += z + 0.5;
        }
        for (int i = 0; i < 6; i++) {
            double v1 = i < 2 ? 7.99 : E;
            int[] c = STICK[i];
            v(p[c[0]][0], p[c[0]][1], p[c[0]][2], 7, v1); v(p[c[1]][0], p[c[1]][1], p[c[1]][2], 8.99, v1);
            v(p[c[2]][0], p[c[2]][1], p[c[2]][2], 8.99, 6); v(p[c[3]][0], p[c[3]][1], p[c[3]][2], 7, 6);
        }
        return true;
    }

    public boolean renderBlockLadder(Block b, int x, int y, int z) {
        slot(b.getBlockTextureFromSide(0));
        col(bright(b, x, y, z));
        double o = 0.05;
        int m = meta(x, y, z);
        if (m == 5) { v(x + o, y + 1, z + 1, 0, 0); v(x + o, y, z + 1, 0, E); v(x + o, y, z, E, E); v(x + o, y + 1, z, E, 0); }
        if (m == 4) { v(x + 1 - o, y, z + 1, E, E); v(x + 1 - o, y + 1, z + 1, E, 0); v(x + 1 - o, y + 1, z, 0, 0); v(x + 1 - o, y, z, 0, E); }
        if (m == 3) { v(x + 1, y, z + o, E, E); v(x + 1, y + 1, z + o, E, 0); v(x, y + 1, z + o, 0, 0); v(x, y, z + o, 0, E); }
        if (m == 2) { v(x + 1, y + 1, z + 1 - o, 0, 0); v(x + 1, y, z + 1 - o, 0, E); v(x, y, z + 1 - o, E, E); v(x, y + 1, z + 1 - o, E, 0); }
        return true;
    }

    public boolean renderBlockMinecartTrack(Block b, int x, int y, int z) {
        int m = meta(x, y, z);
        slot(b.getBlockTextureFromSideAndMetadata(0, m));

        if (m > 9 || b.blockID == 27 || b.blockID == 28) m &= 7;
        col(bright(b, x, y, z));
        double x0 = x + 1, x1 = x + 1, x2 = x, x3 = x, z0 = z, z1 = z + 1, z2 = z + 1, z3 = z, y0 = y + 0.0625, y1 = y0, y2 = y0, y3 = y0;
        if (m == 1 || m == 2 || m == 3 || m == 7) { x0 = x3 = x + 1; x1 = x2 = x; z0 = z1 = z + 1; z2 = z3 = z; }
        else if (m == 8) { x0 = x1 = x; x2 = x3 = x + 1; z0 = z3 = z + 1; z1 = z2 = z; }
        else if (m == 9) { x0 = x3 = x; x1 = x2 = x + 1; z0 = z1 = z; z2 = z3 = z + 1; }
        if (m == 2 || m == 4) { y0++; y3++; } else if (m == 3 || m == 5) { y1++; y2++; }
        v(x0, y0, z0, E, 0); v(x1, y1, z1, E, E); v(x2, y2, z2, 0, E); v(x3, y3, z3, 0, 0);
        v(x3, y3, z3, 0, 0); v(x2, y2, z2, 0, E); v(x1, y1, z1, E, E); v(x0, y0, z0, E, 0);
        return true;
    }

    boolean wired(int x, int y, int z, int dir) {
        int i = id(x, y, z);
        if (i == 55) return true;
        if (i == 0) return false;
        Block b = Block.blocksList[i];
        if (b != null && b.canProvidePower()) return true;
        return (i == 93 || i == 94) && dir == OPPOSITE[meta(x, y, z) & 3];
    }
    boolean goes(int x, int y, int z, int dir, boolean lid) {
        if (wired(x, y, z, dir)) return true;
        return cube(x, y, z) ? !lid && wired(x, y + 1, z, -1) : wired(x, y - 1, z, -1);
    }
    public boolean renderBlockRedstoneWire(Block b, int x, int y, int z) {
        int m = meta(x, y, z), tex = b.getBlockTextureFromSideAndMetadata(1, m);
        float f = bright(b, x, y, z), p = m / 15f;
        float r = m == 0 ? 0.3f : p * 0.6f + 0.4f, g = Math.max(p * p * 0.7f - 0.5f, 0f), bl = Math.max(p * p * 0.6f - 0.7f, 0f);
        boolean lid = cube(x, y + 1, z);
        boolean w = goes(x - 1, y, z, 1, lid), e = goes(x + 1, y, z, 3, lid), n = goes(x, y, z - 1, 2, lid), s = goes(x, y, z + 1, 0, lid);
        int way = (w || e) && !n && !s ? 1 : (n || s) && !e && !w ? 2 : 0;
        double x0 = x, x1 = x + 1, z0 = z, z1 = z + 1, u0 = 0, u1 = E, v0 = 0, v1 = E, h = y + 0.015625, c = 0.3125;
        if (way == 0 && (w || e || n || s)) {
            if (!w) { x0 += c; u0 += 5; }
            if (!e) { x1 -= c; u1 -= 5; }
            if (!n) { z0 += c; v0 += 5; }
            if (!s) { z1 -= c; v1 -= 5; }
        }
        double up = y + 1.021875, a = 0.015625;

        for (int k = 0; k < 2; k++) {
            if (k == 0) Tessellator.instance.setColorOpaque_F(f * r, f * g, f * bl); else col(f);
            slot(tex); tu += way == 0 ? 0 : 16; tv += k * 16;
            v(x1, h, z1, u1, v1); v(x1, h, z0, way == 2 ? u0 : u1, way == 2 ? v1 : v0); v(x0, h, z0, u0, v0); v(x0, h, z1, way == 2 ? u1 : u0, way == 2 ? v0 : v1);
            if (lid) continue;
            slot(tex); tu += 16; tv += k * 16;
            if (cube(x - 1, y, z) && id(x - 1, y + 1, z) == 55) { v(x + a, up, z + 1, E, 0); v(x + a, y, z + 1, 0, 0); v(x + a, y, z, 0, E); v(x + a, up, z, E, E); }
            if (cube(x + 1, y, z) && id(x + 1, y + 1, z) == 55) { v(x + 1 - a, y, z + 1, 0, E); v(x + 1 - a, up, z + 1, E, E); v(x + 1 - a, up, z, E, 0); v(x + 1 - a, y, z, 0, 0); }
            if (cube(x, y, z - 1) && id(x, y + 1, z - 1) == 55) { v(x + 1, y, z + a, 0, E); v(x + 1, up, z + a, E, E); v(x, up, z + a, E, 0); v(x, y, z + a, 0, 0); }
            if (cube(x, y, z + 1) && id(x, y + 1, z + 1) == 55) { v(x + 1, up, z + 1 - a, E, 0); v(x + 1, y, z + 1 - a, 0, 0); v(x, y, z + 1 - a, 0, E); v(x, up, z + 1 - a, E, E); }
        }
        return true;
    }

    boolean burns(int x, int y, int z) { return Block.fire.canBlockCatchFire(blockAccess, x, y, z); }

    void flame(double xa, double za, double xb, double zb, double xc, double zc, double xd, double zd, double y, double h, boolean mir) {
        double a = mir ? E : 0, b = E - a;
        v(xa, h, za, a, 0); v(xb, y, zb, a, E); v(xc, y, zc, b, E); v(xd, h, zd, b, 0);
    }
    void flame2(double xa, double za, double xb, double zb, double xc, double zc, double xd, double zd, double y, double h, boolean mir) {
        flame(xa, za, xb, zb, xc, zc, xd, zd, y, h, mir);
        flame(xd, zd, xc, zc, xb, zb, xa, za, y, h, !mir);
    }
    public boolean renderBlockFire(Block b, int x, int y, int z) {
        slot(b.getBlockTextureFromSide(0));
        col(bright(b, x, y, z));
        int high = tv, low = tv + 16;
        double h = y + 1.4;
        if (cube(x, y - 1, z) || burns(x, y - 1, z)) {
            flame(x + 0.2, z + 1, x + 0.7, z + 1, x + 0.7, z, x + 0.2, z, y, h, true);
            flame(x + 0.8, z, x + 0.3, z, x + 0.3, z + 1, x + 0.8, z + 1, y, h, true);
            tv = low;
            flame(x + 1, z + 0.8, x + 1, z + 0.3, x, z + 0.3, x, z + 0.8, y, h, true);
            flame(x, z + 0.2, x, z + 0.7, x + 1, z + 0.7, x + 1, z + 0.2, y, h, true);
            flame(x + 0.1, z, x, z, x, z + 1, x + 0.1, z + 1, y, h, false);
            flame(x + 0.9, z + 1, x + 1, z + 1, x + 1, z, x + 0.9, z, y, h, false);
            tv = high;
            flame(x, z + 0.9, x, z + 1, x + 1, z + 1, x + 1, z + 0.9, y, h, false);
            flame(x + 1, z + 0.1, x + 1, z, x, z, x, z + 0.1, y, h, false);
            return true;
        }
        if ((x + y + z & 1) == 1) tv = low;
        boolean mir = (x / 2 + y / 2 + z / 2 & 1) == 1;
        double o = 0.0625, i = 0.2;
        if (burns(x - 1, y, z)) flame2(x + i, z + 1, x, z + 1, x, z, x + i, z, y + o, h + o, !mir);
        if (burns(x + 1, y, z)) flame2(x + 1 - i, z, x + 1, z, x + 1, z + 1, x + 1 - i, z + 1, y + o, h + o, mir);
        if (burns(x, y, z - 1)) flame2(x, z + i, x, z, x + 1, z, x + 1, z + i, y + o, h + o, !mir);
        if (burns(x, y, z + 1)) flame2(x + 1, z + 1 - i, x + 1, z + 1, x, z + 1, x, z + 1 - i, y + o, h + o, mir);
        if (burns(x, y + 1, z)) {
            double t = y + 1, d = y + 0.8;
            boolean even = (x + y + 1 + z & 1) == 0;
            tv = high;
            if (even) flame(x, z, x + 1, z, x + 1, z + 1, x, z + 1, t, d, true); else flame(x, z + 1, x, z, x + 1, z, x + 1, z + 1, t, d, true);
            tv = low;
            if (even) flame(x + 1, z + 1, x, z + 1, x, z, x + 1, z, t, d, true); else flame(x + 1, z, x + 1, z + 1, x, z + 1, x, z, t, d, true);
        }
        return true;
    }

    public boolean renderBlockFluids(Block b, int x, int y, int z) {
        int c = b.colorMultiplier(blockAccess, x, y, z);
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, bl = (c & 255) / 255f;
        Tessellator t = Tessellator.instance;
        int m = meta(x, y, z);
        boolean any = false;
        Material mat = b.blockMaterial;
        double nw = method_43(x, y, z, mat), sw = method_43(x, y, z + 1, mat), se = method_43(x + 1, y, z + 1, mat), ne = method_43(x + 1, y, z, mat);
        if (shows(b, x, y, z, 1)) {
            any = true;
            double flow = flow(x, y, z, mat);
            boolean runs = flow > -999;
            slot(b.getBlockTextureFromSideAndMetadata(runs ? 2 : 1, m));
            double mid = runs ? 16 : 8, a = runs ? flow : 0, s = Math.sin(a) * 8, k = Math.cos(a) * 8;
            float f = bright(b, x, y, z);
            t.setColorOpaque_F(f * r, f * g, f * bl);
            v(x, y + nw, z, mid - k - s, mid - k + s); v(x, y + sw, z + 1, mid - k + s, mid + k + s);
            v(x + 1, y + se, z + 1, mid + k + s, mid + k - s); v(x + 1, y + ne, z, mid + k - s, mid - k - s);
        }
        if (shows(b, x, y, z, 0)) {
            any = true;
            col(0.5f * bright(b, x, y - 1, z));
            face(0, b, x, y, z, b.getBlockTextureFromSide(0));
        }
        for (int s = 2; s < 6; s++) {
            if (!shows(b, x, y, z, s)) continue;
            any = true;
            slot(b.getBlockTextureFromSideAndMetadata(s, m));
            double h0 = s == 2 ? nw : s == 3 ? se : s == 4 ? sw : ne, h1 = s == 2 ? ne : s == 3 ? sw : s == 4 ? nw : se;
            double xa = s == 3 || s == 5 ? x + 1 : x, xb = s == 2 || s == 5 ? x + 1 : x, za = s == 3 || s == 4 ? z + 1 : z, zb = s == 3 || s == 5 ? z + 1 : z;
            float f = bright(b, x + DX[s], y, z + DZ[s]) * SHADE[s];
            t.setColorOpaque_F(f * r, f * g, f * bl);
            v(xa, y + h0, za, 0, (1 - h0) * 16); v(xb, y + h1, zb, E, (1 - h1) * 16); v(xb, y, zb, E, E); v(xa, y, za, 0, E);
        }
        return any;
    }
    static float air(int m) { return ((m >= 8 ? 0 : m) + 1) / 9f; }

    public float method_43(int x, int y, int z, Material mat) {
        int n = 0;
        float sum = 0;
        for (int i = 0; i < 4; i++) {
            int a = x - (i & 1), c = z - (i >> 1 & 1);
            if (SWorld.getBlockMaterial(blockAccess, a, y + 1, c) == mat) return 1f;
            Material o = SWorld.getBlockMaterial(blockAccess, a, y, c);
            if (o == mat) {
                int m = meta(a, y, c);
                if (m >= 8 || m == 0) { sum += air(m) * 10f; n += 10; }
                sum += air(m); n++;
            } else if (!o.isSolid()) { sum++; n++; }
        }
        return 1f - sum / n;
    }
    int level(int x, int y, int z, Material mat) {
        if (SWorld.getBlockMaterial(blockAccess, x, y, z) != mat) return -1;
        int m = meta(x, y, z);
        return m >= 8 ? 0 : m;
    }

    double flow(int x, int y, int z, Material mat) {
        int me = level(x, y, z, mat);
        double fx = 0, fz = 0;
        for (int s = 2; s < 6; s++) {
            int a = x + DX[s], c = z + DZ[s], l = level(a, y, c, mat), d = 0;
            if (l >= 0) d = l - me;
            else if (!SWorld.getBlockMaterial(blockAccess, a, y, c).getIsSolid() && (l = level(a, y - 1, c, mat)) >= 0) d = l - (me - 8);
            fx += DX[s] * d; fz += DZ[s] * d;
        }
        return fx == 0 && fz == 0 ? -1000 : Math.atan2(fz, fx) - Math.PI / 2;
    }

    public void renderBlockFallingSand(Block b, World w, int x, int y, int z) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int s = 0; s < 6; s++) {
            float o = b.getBlockBrightness(w, x + DX[s], y + DY[s], z + DZ[s]), f = b.getBlockBrightness(w, x, y, z);
            col(SHADE[s] * Math.max(f, o));
            face(s, b, -0.5, -0.5, -0.5, b.getBlockTextureFromSide(s));
        }
        t.draw();
    }

    void sides(Block b, int meta, float pull) {
        Tessellator t = Tessellator.instance;
        for (int s = 0; s < 6; s++) {
            t.startDrawingQuads();
            t.setNormal(DX[s], DY[s], DZ[s]);
            face(s, b, s > 3 ? -DX[s] * pull : 0, 0, s == 2 || s == 3 ? -DZ[s] * pull : 0, meta < 0 ? b.getBlockTextureFromSide(s) : b.getBlockTextureFromSideAndMetadata(s, meta));
            t.draw();
        }
    }
    void part(Block b, float x0, float y0, float z0, float x1, float y1, float z1) { b.setBlockBounds(x0, y0, z0, x1, y1, z1); sides(b, -1, 0); }
    public void renderBlockOnInventory(Block b, int meta, float light) {
        Tessellator t = Tessellator.instance;
        if (field_81) {
            int c = b.getRenderColor(meta);
            GL11.glColor4f((c >> 16 & 255) / 255f * light, (c >> 8 & 255) / 255f * light, (c & 255) / 255f * light, 1f);
        }
        int type = b.getRenderType();
        if (type == 1 || type == 2 || type == 6) {
            t.startDrawingQuads();
            t.setNormal(0f, -1f, 0f);
            if (type == 1) renderCrossedSquares(b, meta, -0.5, -0.5, -0.5);
            else if (type == 6) method_56(b, meta, -0.5, -0.5, -0.5);
            else renderTorchAtAngle(b, -0.5, -0.5, -0.5, 0, 0);
            t.draw();
            return;
        }
        BaseMod m = ModLoader.model_owner(type);
        if (m != null) { m.RenderInvBlock(this, b, meta, type); return; }
        if (type != 0 && type != 16 && type != 13 && type != 10 && type != 11) return;
        GL11.glTranslatef(-0.5f, -0.5f, -0.5f);
        if (type == 10) {
            part(b, 0f, 0f, 0f, 1f, 1f, 0.5f);
            part(b, 0f, 0f, 0.5f, 1f, 0.5f, 1f);
        } else if (type == 11) {
            float k = 0.125f, h = 0.0625f;
            part(b, 0.5f - k, 0f, 0f, 0.5f + k, 1f, k * 2f);
            part(b, 0.5f - k, 0f, 1f - k * 2f, 0.5f + k, 1f, 1f);
            part(b, 0.5f - h, 1f - h * 3f, -h * 2f, 0.5f + h, 1f - h, 1f + h * 2f);
            part(b, 0.5f - h, 0.5f - h * 3f, -h * 2f, 0.5f + h, 0.5f - h, 1f + h * 2f);
        } else {
            b.setBlockBoundsForItemRender();
            sides(b, type == 13 ? -1 : type == 16 ? 1 : meta, type == 13 ? 0.0625f : 0);
        }
        if (type == 10 || type == 11) b.setBlockBounds(0f, 0f, 0f, 1f, 1f, 1f);
        GL11.glTranslatef(0.5f, 0.5f, 0.5f);
    }
    public static boolean renderItemIn3d(int type) {
        return type == 0 || type == 13 || type == 10 || type == 11 || type == 16 || ModLoader.RenderBlockIsItemFull3D(type);
    }
}

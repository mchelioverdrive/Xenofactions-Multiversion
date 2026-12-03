package com.hfr.render.block;

import com.hfr.blocks.BlockDummyable;
import com.hfr.client.render.ModelBounds;
import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

public final class RenderFortifications implements ISimpleBlockRenderingHandler {
    private static final int[][] FACES = {
            {1, 0, 3, 2}, {4, 5, 6, 7}, {0, 4, 7, 3}, {5, 1, 2, 6}, {3, 7, 6, 2}, {0, 1, 5, 4}
    };
    private static final int[] NORMAL_X = {0, 0, -1, 1, 0, 0};
    private static final int[] NORMAL_Y = {0, 0, 0, 0, 1, -1};
    private static final int[] NORMAL_Z = {-1, 1, 0, 0, 0, 0};
    private static final int[] SIN = {0, 1, 0, -1};
    private static final int[] COS = {1, 0, -1, 0};

    public enum Shape {
        PALISADE(
                box(-.45F, 0, -1.49F, .45F, .19F, 1.49F),
                box(-.33F, .19F, -1.41F, .33F, 3.36F, 1.41F),
                box(-.47F, .44F, -1.49F, .47F, .60F, 1.49F),
                box(-.47F, 2.37F, -1.49F, .47F, 2.55F, 1.49F),
                box(-.44F, 0, -1.44F, .44F, 3.68F, -.99F),
                box(-.44F, 0, -.24F, .44F, 3.68F, .24F),
                box(-.44F, 0, .99F, .44F, 3.68F, 1.44F)),
        MASONRY(
                box(-.49F, 0, -1.49F, .49F, .35F, 1.49F),
                box(-.39F, .35F, -1.48F, .39F, 2.97F, 1.48F),
                box(-.46F, 2.97F, -1.49F, .46F, 3.15F, 1.49F),
                box(-.42F, 3.15F, -1.49F, .42F, 3.615F, -.91F),
                box(-.42F, 3.15F, -.29F, .42F, 3.615F, .29F),
                box(-.42F, 3.15F, .91F, .42F, 3.615F, 1.49F)),
        BARRIER(
                box(-.49F, 0, -1.48F, .49F, .35F, 1.48F),
                box(-.35F, .35F, -1.46F, .35F, 5.62F, 1.46F),
                box(-.47F, 0, -1.44F, .47F, 5.62F, -1.13F),
                box(-.47F, 0, -.16F, .47F, 5.62F, .16F),
                box(-.47F, 0, 1.13F, .47F, 5.62F, 1.44F),
                box(-.46F, 4.48F, -1.49F, .46F, 4.69F, 1.49F),
                box(-.47F, 5.62F, -1.49F, .47F, 5.82F, 1.49F)),
        SANDBAGS(
                box(-.24F, .01F, -.49F, .24F, .30F, -.015F),
                box(-.24F, .01F, .015F, .24F, .30F, .49F),
                box(-.22F, .30F, -.48F, .22F, .64F, -.27F),
                box(-.24F, .30F, -.25F, .24F, .64F, .25F),
                box(-.22F, .30F, .27F, .22F, .64F, .48F),
                box(-.23F, .64F, -.49F, .23F, .97F, -.015F),
                box(-.23F, .64F, .015F, .23F, .97F, .49F));

        private final Box[] geometry;

        Shape(Box... geometry) {
            this.geometry = geometry;
        }
    }

    private final int renderId;
    private final Shape shape;

    public RenderFortifications(int renderId, Shape shape) {
        this.renderId = renderId;
        this.shape = shape;
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block,
                                    int modelId, RenderBlocks renderer) {
        int metadata = world.getBlockMetadata(x, y, z);
        if (shape != Shape.SANDBAGS && metadata < BlockDummyable.offset + 2) return true;

        int turns = shape == Shape.SANDBAGS ? (metadata < 4 ? 0 : 1)
                : ModelBounds.rotation(metadata - BlockDummyable.offset) / 90;
        Tessellator mesh = Tessellator.instance;
        mesh.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        emit(mesh, icon(block, metadata, renderer), x + .5, y, z + .5, turns, true);
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        if (shape != Shape.SANDBAGS) return;
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        emit(mesh, icon(block, metadata, renderer), 0, -.5, 0, 0, false);
        mesh.draw();
    }

    private static IIcon icon(Block block, int metadata, RenderBlocks renderer) {
        return renderer.hasOverrideBlockTexture() ? renderer.overrideBlockTexture : block.getIcon(0, metadata);
    }

    private void emit(Tessellator mesh, IIcon icon, double x, double y, double z, int turns, boolean world) {
        int sin = SIN[turns];
        int cos = COS[turns];
        double u0 = icon.getInterpolatedU(.25), u1 = icon.getInterpolatedU(15.75);
        double v0 = icon.getInterpolatedV(.25), v1 = icon.getInterpolatedV(15.75);
        for (Box box : shape.geometry) {
            for (int face = 0; face < FACES.length; face++) {
                int nx = NORMAL_X[face] * cos + NORMAL_Z[face] * sin;
                int ny = NORMAL_Y[face];
                int nz = NORMAL_Z[face] * cos - NORMAL_X[face] * sin;
                mesh.setNormal(nx, ny, nz);
                float light = world ? (ny == 1 ? 1F : ny == -1 ? .52F : nx == 0 ? .84F : .73F) : 1F;
                mesh.setColorOpaque_F(light, light, light);
                int[] corners = FACES[face];
                for (int i = 0; i < corners.length; i++) {
                    int start = corners[i] * 3;
                    float vx = box.vertices[start], vy = box.vertices[start + 1], vz = box.vertices[start + 2];
                    mesh.addVertexWithUV(x + vx * cos + vz * sin, y + vy, z + vz * cos - vx * sin,
                            i == 0 || i == 3 ? u0 : u1, i < 2 ? v1 : v0);
                }
            }
        }
    }

    private static Box box(float x, float y, float z, float xx, float yy, float zz) {
        return new Box(new float[]{x, y, z, xx, y, z, xx, yy, z, x, yy, z,
                x, y, zz, xx, y, zz, xx, yy, zz, x, yy, zz});
    }

    private static final class Box {
        private final float[] vertices;

        Box(float[] vertices) {
            this.vertices = vertices;
        }
    }

    @Override public boolean shouldRender3DInInventory(int modelId) { return shape == Shape.SANDBAGS; }
    @Override public int getRenderId() { return renderId; }
}

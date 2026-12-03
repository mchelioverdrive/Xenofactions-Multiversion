package com.hfr.render.tileentity;

import com.hfr.blocks.BlockDummyable;
import com.hfr.blocks.ModBlocks;
import com.hfr.client.render.GpuModel;
import com.hfr.client.render.ModelBounds;
import com.hfr.client.render.RenderMetrics;
import com.hfr.client.render.RenderState;
import com.hfr.main.ResourceManager;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class RenderProp extends TileEntitySpecialRenderer {
    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        Block block = tile.getBlockType();
        GpuModel model;
        ResourceLocation texture;
        if (block == ModBlocks.hesco_block) {
            model = ResourceManager.hesco;
            texture = ResourceManager.hesco_tex;
        } else if (block == ModBlocks.tp_tent) {
            model = ResourceManager.tent;
            texture = ResourceManager.tent_tex;
        } else if (block == ModBlocks.statue) {
            model = ResourceManager.statue;
            texture = ResourceManager.statue_tex;
        } else {
            return;
        }

        RenderMetrics.tesr(4);
        try (RenderState state = RenderState.model()) {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(ModelBounds.rotation(tile.getBlockMetadata() - BlockDummyable.offset), 0, 1, 0);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_CULL_FACE);
            RenderMetrics.bind(texture);
            model.renderAll();
        }
    }
}

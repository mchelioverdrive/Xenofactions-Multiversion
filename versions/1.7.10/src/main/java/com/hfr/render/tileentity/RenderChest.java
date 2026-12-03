package com.hfr.render.tileentity;

import com.hfr.lib.RefStrings;
import com.hfr.tileentity.clowder.TileEntityOfficerChest;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public final class RenderChest extends TileEntitySpecialRenderer {
    private static final ResourceLocation SKIN = new ResourceLocation(RefStrings.MODID, "textures/models/chest.png");
    private static final float PIXEL = 1 / 16F;

    private final ModelRenderer caseBody;
    private final ModelRenderer lid;

    public RenderChest() {
        ModelBase geometry = new ModelBase() {};
        geometry.textureWidth = 64;
        geometry.textureHeight = 64;

        caseBody = new ModelRenderer(geometry, 0, 0).addBox(-7, 0, -7, 14, 10, 14);
        lid = new ModelRenderer(geometry, 0, 26).addBox(-7, 0, -14, 14, 4, 14);
        lid.setRotationPoint(0, 10, 7);
        lid.setTextureOffset(0, 48).addBox(-4, -1, -15, 3, 4, 1);
        lid.setTextureOffset(8, 48).addBox(1, -1, -15, 3, 4, 1);
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntityOfficerChest chest = (TileEntityOfficerChest) tile;
        float opening = chest.lidOpening(partialTicks);
        lid.rotateAngleX = (float) (Math.PI * 0.46) * opening * opening * (3 - 2 * opening);

        bindTexture(SKIN);
        GL11.glPushAttrib(GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5, y, z + 0.5);
            GL11.glRotatef(rotation(chest.hasWorldObj() ? chest.getBlockMetadata() : 2), 0F, 1F, 0F);
            GL11.glColor4f(1F, 1F, 1F, 1F);
            caseBody.render(PIXEL);
            lid.render(PIXEL);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static int rotation(int front) {
        switch (front) {
            case 3: return 180;
            case 4: return 90;
            case 5: return -90;
            default: return 0;
        }
    }
}

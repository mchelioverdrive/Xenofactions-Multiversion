package com.hfr.render.model;

import com.hfr.client.flag.FactionFlagTextureManager;
import com.hfr.client.render.RenderState;
import com.hfr.clowder.ClowderFlag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** The frame follows the vanilla torso pose. The cloth uses the saved faction design. */
public final class ModelSashimono extends ModelBiped {
    private static final ClowderFlag[] FLAGS = ClowderFlag.values();
    private final ModelRenderer frame;

    public ModelSashimono() {
        textureWidth = 64;
        textureHeight = 64;

        frame = new ModelRenderer(this, 0, 0).addBox(-1, -27, 6, 2, 34, 2);
        frame.setTextureOffset(10, 0).addBox(-8, -24, 6, 16, 2, 2);
        frame.setTextureOffset(10, 10).addBox(-4, 3, 2, 8, 4, 5);
        frame.setTextureOffset(14, 22).addBox(-2, -28, 5, 4, 2, 4);
    }

    @Override
    public void render(Entity entity, float swing, float stride, float age, float yaw, float pitch, float scale) {
        isSneak = entity.isSneaking();
        ItemStack held = ((EntityLivingBase) entity).getEquipmentInSlot(0);
        heldItemRight = held != null ? 1 : 0;
        aimedBow = false;
        if (held != null && entity instanceof EntityPlayer && ((EntityPlayer) entity).getItemInUseCount() > 0) {
            EnumAction action = held.getItemUseAction();
            if (action == EnumAction.block) heldItemRight = 3;
            aimedBow = action == EnumAction.bow;
        }
        setRotationAngles(swing, stride, age, yaw, pitch, scale, entity);

        try (RenderState state = new RenderState()) {
            bipedBody.showModel = true;
            bipedBody.postRender(scale);
            frame.render(scale);

            if (entity instanceof EntityPlayer) {
                ItemStack banner = ((EntityPlayer) entity).inventory.armorInventory[0];
                if (banner != null && banner.hasTagCompound()) drawDesign(banner.getTagCompound(), scale);
            }
        }
    }

    private static void drawDesign(NBTTagCompound design, float scale) {
        if (!design.hasKey("flag")) return;
        int ordinal = design.getInteger("flag");
        ClowderFlag pattern = ordinal > 0 && ordinal < FLAGS.length ? FLAGS[ordinal] : ClowderFlag.TRICOLOR;

        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);

        String faction = design.getString("flagFaction");
        if (!faction.isEmpty() && !design.getString("flagHash").isEmpty()) {
            drawCloth(FactionFlagTextureManager.getFlagTexture(faction), 0xFFFFFF, scale);
        } else {
            drawCloth(pattern.getFlag(), design.getInteger("color"), scale);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1F, -1F);
            drawCloth(pattern.getFlagOverlay(), 0xFFFFFF, scale);
        }
    }

    private static void drawCloth(ResourceLocation texture, int color, float scale) {
        Minecraft.getMinecraft().renderEngine.bindTexture(texture);
        float left = -7.5F * scale, right = 7.5F * scale;
        float top = -22.5F * scale, bottom = -12.5F * scale, depth = 8.1F * scale;
        Tessellator mesh = Tessellator.instance;
        mesh.startDrawingQuads();
        mesh.setColorOpaque_I(color);
        mesh.setNormal(0, 0, 1);
        mesh.addVertexWithUV(left, top, depth, 0, 0);
        mesh.addVertexWithUV(right, top, depth, 1, 0);
        mesh.addVertexWithUV(right, bottom, depth, 1, 1);
        mesh.addVertexWithUV(left, bottom, depth, 0, 1);
        mesh.setNormal(0, 0, -1);
        mesh.addVertexWithUV(right, top, depth, 0, 0);
        mesh.addVertexWithUV(left, top, depth, 1, 0);
        mesh.addVertexWithUV(left, bottom, depth, 1, 1);
        mesh.addVertexWithUV(right, bottom, depth, 0, 1);
        mesh.draw();
    }
}

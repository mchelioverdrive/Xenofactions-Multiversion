package com.hfr.items;

import com.hfr.render.model.ModelSashimono;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

public final class ItemBanner extends ItemArmor {
    private static final int BANNER_SLOT = 3;

    @SideOnly(Side.CLIENT)
    private ModelBiped wornBanner;

    public ItemBanner(ArmorMaterial material, int renderIndex, int armorType) {
        super(material, renderIndex, armorType);
    }

    @Override
    public boolean isValidArmor(ItemStack stack, int armorType, Entity wearer) {
        return armorType == BANNER_SLOT;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase wearer, ItemStack stack, int armorSlot) {
        if (wornBanner == null) wornBanner = new ModelSashimono();
        return wornBanner;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity wearer, int slot, String layer) {
        return "hfr:textures/armor/ModelSashimono.png";
    }
}

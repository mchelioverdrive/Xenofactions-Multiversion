package com.hfr.blocks.clowder;

import com.hfr.blocks.ModBlocks;
import com.hfr.main.MainRegistry;
import com.hfr.tileentity.clowder.TileEntityOfficerChest;
import cpw.mods.fml.common.network.internal.FMLNetworkHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class OfficerChest extends BlockContainer {
    public OfficerChest() {
        super(Material.wood);
        setBlockBounds(1 / 16F, 0, 1 / 16F, 15 / 16F, 14 / 16F, 15 / 16F);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityOfficerChest();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && !player.isSneaking()) {
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof TileEntityOfficerChest && ((TileEntityOfficerChest) tile).tryOpen(player)) {
                FMLNetworkHandler.openGui(player, MainRegistry.instance, ModBlocks.guiID_chest, world, x, y, z);
            }
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int heading = MathHelper.floor_double(placer.rotationYaw / 90.0 + 0.5) & 3;
        int front = Direction.directionToFacing[Direction.rotateOpposite[heading]];
        world.setBlockMetadataWithNotify(x, y, z, front, 3);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block oldBlock, int metadata) {
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof TileEntityOfficerChest) {
                TileEntityOfficerChest chest = (TileEntityOfficerChest) tile;
                for (int slot = 0; slot < chest.getSizeInventory(); slot++) {
                    ItemStack stack = chest.getStackInSlotOnClosing(slot);
                    if (stack == null || stack.stackSize <= 0) continue;
                    EntityItem drop = new EntityItem(world, x + 0.5, y + 0.4, z + 0.5, stack);
                    drop.delayBeforeCanPickup = 10;
                    world.spawnEntityInWorld(drop);
                }
                world.func_147453_f(x, y, z, oldBlock);
            }
        }
        super.breakBlock(world, x, y, z, oldBlock, metadata);
    }

    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int getRenderType() { return -1; }
}

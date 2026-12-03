package com.hfr.tileentity.clowder;

import com.hfr.clowder.Clowder;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

public final class TileEntityOfficerChest extends TileEntity implements IInventory {
    private static final int SLOT_COUNT = 27;
    private static final int VIEWERS_EVENT = 1;

    private InventoryBasic storage = emptyInventory("");
    private int viewers;
    private int lidProgress;
    private int previousLidProgress;

    public TileEntityOfficerChest() {
        watchInventory();
    }

    private static InventoryBasic emptyInventory(String name) {
        return new InventoryBasic(name.isEmpty() ? "container.chest" : name, !name.isEmpty(), SLOT_COUNT);
    }

    private void watchInventory() {
        storage.func_110134_a(inventory -> markDirty());
    }

    @Override public int getSizeInventory() { return SLOT_COUNT; }
    @Override public int getInventoryStackLimit() { return storage.getInventoryStackLimit(); }
    @Override public String getInventoryName() { return storage.getInventoryName(); }
    @Override public boolean hasCustomInventoryName() { return storage.hasCustomInventoryName(); }
    @Override public ItemStack getStackInSlot(int slot) { return storage.getStackInSlot(slot); }
    @Override public ItemStack decrStackSize(int slot, int amount) { return storage.decrStackSize(slot, amount); }
    @Override public ItemStack getStackInSlotOnClosing(int slot) { return storage.getStackInSlotOnClosing(slot); }
    @Override public void setInventorySlotContents(int slot, ItemStack stack) { storage.setInventorySlotContents(slot, stack); }
    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) { return storage.isItemValidForSlot(slot, stack); }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        storage = emptyInventory(tag.getString("CustomName"));
        NBTTagList items = tag.getTagList("Items", 10);
        for (int index = 0; index < items.tagCount(); index++) {
            NBTTagCompound item = items.getCompoundTagAt(index);
            int slot = item.getByte("Slot") & 255;
            if (slot < SLOT_COUNT) {
                ItemStack stack = ItemStack.loadItemStackFromNBT(item);
                if (stack != null) {
                    int savedCount = stack.stackSize;
                    storage.setInventorySlotContents(slot, stack);
                    stack.stackSize = savedCount;
                }
            }
        }
        watchInventory();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList items = new NBTTagList();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack stack = storage.getStackInSlot(slot);
            if (stack != null) {
                NBTTagCompound item = new NBTTagCompound();
                item.setByte("Slot", (byte) slot);
                items.appendTag(stack.writeToNBT(item));
            }
        }
        tag.setTag("Items", items);
        if (hasCustomInventoryName()) tag.setString("CustomName", getInventoryName());
    }

    public boolean tryOpen(EntityPlayer player) {
        if (!isInReach(player)) return false;
        Clowder faction = Clowder.getClowderFromPlayer(player);
        if (faction != null && faction.getPermLevel(player) >= 2) return true;

        ChatComponentTranslation message = new ChatComponentTranslation(
                faction == null ? "xf.officer_chest.no_faction" : "xf.officer_chest.rank_required");
        message.getChatStyle().setColor(EnumChatFormatting.RED);
        player.addChatComponentMessage(message);
        return false;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        if (!isInReach(player)) return false;
        if (worldObj.isRemote) return true;
        Clowder faction = Clowder.getClowderFromPlayer(player);
        return faction != null && faction.getPermLevel(player) >= 2;
    }

    private boolean isInReach(EntityPlayer player) {
        return worldObj != null && player.worldObj == worldObj && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
                && player.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64.0;
    }

    @Override public void openInventory() { changeViewers(1); }
    @Override public void closeInventory() { changeViewers(-1); }

    private void changeViewers(int change) {
        if (worldObj == null || worldObj.isRemote || isInvalid()) return;
        boolean wasOpen = viewers > 0;
        viewers = Math.max(0, viewers + change);
        boolean open = viewers > 0;
        if (open != wasOpen) {
            worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5,
                    open ? "random.chestopen" : "random.chestclosed", 0.5F, 1F);
        }
        Block block = getBlockType();
        worldObj.addBlockEvent(xCoord, yCoord, zCoord, block, VIEWERS_EVENT, viewers);
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord, zCoord, block);
        worldObj.notifyBlocksOfNeighborChange(xCoord, yCoord - 1, zCoord, block);
    }

    @Override
    public boolean receiveClientEvent(int event, int argument) {
        if (event != VIEWERS_EVENT) return super.receiveClientEvent(event, argument);
        if (worldObj.isRemote) viewers = argument;
        return true;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("Viewers", viewers);
        if (hasCustomInventoryName()) data.setString("CustomName", getInventoryName());
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, data);
    }

    @Override
    public void onDataPacket(NetworkManager network, S35PacketUpdateTileEntity packet) {
        NBTTagCompound data = packet.func_148857_g();
        viewers = data.getInteger("Viewers");
        if (data.hasKey("CustomName", 8)) storage.func_110133_a(data.getString("CustomName"));
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            previousLidProgress = lidProgress;
            lidProgress = Math.max(0, Math.min(10, lidProgress + (viewers > 0 ? 1 : -1)));
        }
    }

    public float lidOpening(float partialTicks) {
        return (previousLidProgress + (lidProgress - previousLidProgress) * partialTicks) / 10F;
    }
}

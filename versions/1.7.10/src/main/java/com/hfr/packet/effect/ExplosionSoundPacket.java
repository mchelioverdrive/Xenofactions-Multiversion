package com.hfr.packet.effect;

import com.hfr.main.MainRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.util.ChunkCoordinates;

public final class ExplosionSoundPacket implements IMessage {
    private ChunkCoordinates origin;
    private float strength;

    public ExplosionSoundPacket() {}

    public ExplosionSoundPacket(int x, int y, int z, float strength) {
        origin = new ChunkCoordinates(x, y, z);
        this.strength = strength;
    }

    @Override
    public void fromBytes(ByteBuf input) {
        origin = new ChunkCoordinates(input.readInt(), input.readInt(), input.readInt());
        strength = input.readFloat();
    }

    @Override
    public void toBytes(ByteBuf output) {
        output.writeInt(origin.posX).writeInt(origin.posY).writeInt(origin.posZ).writeFloat(strength);
    }

    public static final class Handler implements IMessageHandler<ExplosionSoundPacket, IMessage> {
        @Override
        public IMessage onMessage(ExplosionSoundPacket message, MessageContext context) {
            ChunkCoordinates source = message.origin;
            MainRegistry.proxy.spawnEFX(source.posX, source.posY, source.posZ, message.strength);
            return null;
        }
    }
}

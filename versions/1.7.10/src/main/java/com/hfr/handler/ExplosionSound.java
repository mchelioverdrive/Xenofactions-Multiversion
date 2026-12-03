package com.hfr.handler;

import com.hfr.packet.PacketDispatcher;
import com.hfr.packet.effect.AuxParticlePacketNT;
import com.hfr.packet.effect.ExplosionSoundPacket;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

public final class ExplosionSound {
    public static final double max = 8;
    private static final float MINIMUM_STRENGTH = 3;
    private static final int PARTICLE_RADIUS = 150;
    private static final String MCHELI_TYPE = "mcheli.MCH_Explosion";

    private enum Cue {
        CLOSE(50, "hfr:explosion.close"),
        MEDIUM(250, "hfr:explosion.medium"),
        RUMBLE(1000, "hfr:explosion.rumble");

        private final int radiusAtFullStrength;
        private final String event;

        Cue(int radiusAtFullStrength, String event) {
            this.radiusAtFullStrength = radiusAtFullStrength;
            this.event = event;
        }

        private double radius(float strength) {
            return radiusAtFullStrength * (strength / max);
        }
    }

    private static final Cue[] CUES = Cue.values();

    private ExplosionSound() {}

    public static void handleExplosion(World world, Explosion explosion) {
        if (explosion != null) {
            broadcast(world, explosion.explosionX, explosion.explosionY, explosion.explosionZ,
                    explosion.explosionSize, true);
        }
    }

    // MCHeli creates some explosions outside Forge's Detonate event.
    public static void handleMCHeliExplosion(World world, Explosion explosion) {
        if (explosion == null || !MCHELI_TYPE.equals(explosion.getClass().getName())) return;
        if (playsNativeSound(explosion)) {
            handleMCHeliExplosion(world, explosion.explosionX, explosion.explosionY, explosion.explosionZ,
                    explosion.explosionSize);
        }
    }

    public static void handleMCHeliExplosion(World world, double x, double y, double z, float strength) {
        broadcast(world, x, y, z, strength, false);
    }

    private static boolean playsNativeSound(Explosion explosion) {
        try {
            return explosion.getClass().getField("isPlaySound").getBoolean(explosion);
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            return true;
        }
    }

    private static void broadcast(World world, double x, double y, double z, float strength, boolean particles) {
        if (world == null || world.isRemote || !Float.isFinite(strength) || strength < MINIMUM_STRENGTH) return;

        float audibleStrength = Math.min(strength, (float) max);
        int dimension = world.provider.dimensionId;
        PacketDispatcher.wrapper.sendToAllAround(new ExplosionSoundPacket((int) x, (int) y, (int) z, audibleStrength),
                new TargetPoint(dimension, x, y, z, Cue.RUMBLE.radius(audibleStrength)));

        if (particles) {
            NBTTagCompound payload = new NBTTagCompound();
            payload.setString("type", "explosion");
            payload.setFloat("strength", audibleStrength);
            PacketDispatcher.wrapper.sendToAllAround(new AuxParticlePacketNT(payload, x, y, z),
                    new TargetPoint(dimension, x, y, z, PARTICLE_RADIUS));
        }
    }

    public static void handleClient(EntityPlayer player, int x, int y, int z, float strength) {
        if (player == null || !Float.isFinite(strength) || strength < MINIMUM_STRENGTH || strength > max) return;

        double distanceSquared = player.getDistanceSq(x, y, z);
        for (Cue cue : CUES) {
            double radius = cue.radius(strength);
            if (distanceSquared > radius * radius) continue;
            World world = player.worldObj;
            float pitch = 0.8F + world.rand.nextFloat() * 0.4F;
            world.playSound(player.posX, player.posY, player.posZ, cue.event, 100F, pitch, false);
            return;
        }
    }
}

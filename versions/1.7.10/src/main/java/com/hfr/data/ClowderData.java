package com.hfr.data;

import com.hfr.clowder.ClaimNodeSystem;
import com.hfr.clowder.ClaimTerrainService;
import com.hfr.clowder.Clowder;
import com.hfr.clowder.ClowderEvents;
import com.hfr.clowder.ClowderTerritory;
import com.hfr.clowder.FactionCreationCooldownData;
import com.hfr.clowder.PlayerProtectionData;
import com.hfr.command.CommandClowderAdmin;
import com.hfr.config.XFConfig;
import com.hfr.dynmap.XFDynmapIntegration;
import com.hfr.journeymap.ClaimOverlaySync;
import com.hfr.leaderboard.FactionLeaderboards;
import com.hfr.shop.FactionMarketRegistry.Registration;
import com.hfr.shop.PlayerTraderService;
import com.hfr.shop.XShopService;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/** Binds the live faction systems to the save that owns their shared state. */
public final class ClowderData extends WorldSavedData {
    private static final String ID = "hfr_clowder";
    private static final String TERMINALS = "FactionMarketTerminals";
    private static final String CLAIMED_FLAGS = "ClaimedPlayers";
    private static final Set<String> MANAGED_ROOT_TAGS = new HashSet<>(Arrays.asList(
            "clowderCount", "factionIdentityDataVersion", "territory_count", ClaimNodeSystem.TAG,
            "warEnabledRuntime", "warCooldownsDisabled", "warOnlineCheckDisabled", "warStateCheckDisabled",
            "legacyWarEnabled", TERMINALS, CLAIMED_FLAGS));
    private static final Pattern MANAGED_RECORD_TAG = Pattern.compile("(?:[0-9]+_.*|code_[0-9]+|meta_[0-9]+(?:_.*)?)");

    private static ActiveSave active;

    private ClaimNodeSystem.Store claimNodes = new ClaimNodeSystem.Store();
    private final Map<String, Registration> terminals = new LinkedHashMap<>();
    private final Set<UUID> claimedFlags = new HashSet<>();
    private NBTTagCompound pendingLoad;
    private NBTTagCompound extensionTags = new NBTTagCompound();
    private boolean attached;

    public ClowderData(String fileName) {
        super(fileName);
    }

    @Override
    public void readFromNBT(NBTTagCompound raw) {
        // Forge constructs saved data before it supplies the world that owns it.
        pendingLoad = (NBTTagCompound) raw.copy();
        attached = false;
    }

    private void attach(World world) {
        if (attached && pendingLoad == null) {
            claimNodes.bind(this, world);
            return;
        }

        NBTTagCompound source = pendingLoad == null ? new NBTTagCompound() : pendingLoad;
        Clowder.readFromNBT(source);
        ClowderTerritory.readFromNBT(source);
        claimNodes = new ClaimNodeSystem.Store();
        claimNodes.read(source);

        terminals.clear();
        NBTTagList records = source.getTagList(TERMINALS, 10);
        for (int i = 0; i < records.tagCount(); i++) {
            NBTTagCompound record = records.getCompoundTagAt(i);
            Registration terminal = Registration.read(record, world);
            if (terminal != null) terminals.putIfAbsent(record.getString("factionId"), terminal);
        }

        claimedFlags.clear();
        NBTTagList flags = source.getTagList(CLAIMED_FLAGS, 8);
        for (int i = 0; i < flags.tagCount(); i++) {
            try {
                claimedFlags.add(UUID.fromString(flags.getStringTagAt(i)));
            } catch (IllegalArgumentException invalidId) {
                // Old saves may contain stale names in this UUID list.
            }
        }

        extensionTags = new NBTTagCompound();
        for (Object rawKey : source.func_150296_c()) {
            String key = (String) rawKey;
            if (!MANAGED_ROOT_TAGS.contains(key) && !MANAGED_RECORD_TAG.matcher(key).matches()) {
                extensionTags.setTag(key, source.getTag(key).copy());
            }
        }

        long now = System.currentTimeMillis();
        for (Clowder faction : Clowder.clowders) {
            if (faction.migrateCapital()) markDirty();
            faction.reconcileCitiesFounded(null);
            if (faction.buildGraceUntil > now && !faction.hasValidBuildGraceHome()) {
                faction.buildGraceUntil = 0;
                markDirty();
            }
        }
        claimNodes.bind(this, world);
        pendingLoad = null;
        attached = true;
    }

    @Override
    public void writeToNBT(NBTTagCompound out) {
        if (!attached && pendingLoad != null) {
            copyTags(pendingLoad, out);
            return;
        }

        copyTags(extensionTags, out);
        Clowder.writeToNBT(out);
        ClowderTerritory.writeToNBT(out);
        claimNodes.write(out);

        NBTTagList savedTerminals = new NBTTagList();
        for (Map.Entry<String, Registration> entry : terminals.entrySet()) {
            NBTTagCompound record = entry.getValue().write();
            record.setString("factionId", entry.getKey());
            savedTerminals.appendTag(record);
        }
        out.setTag(TERMINALS, savedTerminals);

        NBTTagList savedFlags = new NBTTagList();
        for (UUID player : claimedFlags) savedFlags.appendTag(new NBTTagString(player.toString()));
        out.setTag(CLAIMED_FLAGS, savedFlags);
    }

    private static void copyTags(NBTTagCompound from, NBTTagCompound to) {
        for (Object rawKey : from.func_150296_c()) {
            String key = (String) rawKey;
            to.setTag(key, from.getTag(key).copy());
        }
    }

    public ClaimNodeSystem.Store claimNodes() { return claimNodes; }
    public Registration getMarketTerminal(String factionId) { return terminals.get(factionId); }
    public boolean hasPlayerClaimedFlag(UUID playerId) { return claimedFlags.contains(playerId); }

    public void setMarketTerminal(String factionId, Registration terminal) {
        terminals.put(factionId, terminal);
        markDirty();
    }

    public void clearMarketTerminal(String factionId) {
        if (terminals.remove(factionId) != null) markDirty();
    }

    public void markPlayerClaimedFlag(UUID playerId) {
        if (claimedFlags.add(playerId)) markDirty();
    }

    public static boolean isActiveClaimNodeStore(ClaimNodeSystem.Store store) {
        return active != null && active.data.claimNodes == store;
    }

    public static ClowderData getData(World world) {
        if (world == null || world.isRemote) return null;
        World overworld = DimensionManager.getWorld(0);
        World owner = world.provider == null || world.provider.dimensionId == 0 || overworld == null ? world : overworld;
        if (active != null && active.world == owner) return active.data;

        if (active != null) resetWorldState();
        MapStorage storage = owner.perWorldStorage;
        ClowderData loaded = (ClowderData) storage.loadData(ClowderData.class, ID);
        boolean fresh = loaded == null;
        ClowderData data = fresh ? new ClowderData(ID) : loaded;
        try {
            data.attach(owner);
        } catch (RuntimeException failure) {
            resetWorldState();
            throw failure;
        }
        if (fresh) {
            storage.setData(ID, data);
            data.markDirty();
        }
        active = new ActiveSave(owner, data);
        return data;
    }

    public static void release(World world) {
        if (active != null && active.world == world) resetWorldState();
    }

    public static void resetWorldState() {
        if (active != null) {
            ClowderData previous = active.data;
            NBTTagCompound checkpoint = new NBTTagCompound();
            previous.writeToNBT(checkpoint);
            previous.pendingLoad = checkpoint;
            previous.attached = false;
        }
        active = null;
        FactionLeaderboards.clear();
        ClaimTerrainService.clear();
        Clowder.resetWorldState();
        ClowderTerritory.resetWorldState();
        CommandClowderAdmin.WARENABLED = XFConfig.warEnabledDefault;
        CommandClowderAdmin.WAR_COOLDOWNS_DISABLED = false;
        CommandClowderAdmin.WAR_ONLINE_CHECK_DISABLED = false;
        CommandClowderAdmin.WAR_STATE_CHECK_DISABLED = false;
        CommandClowderAdmin.LEGACY_WAR_ENABLED = false;
        ClowderEvents.resetWorldState();
        PlayerProtectionData.resetWorldState();
        FactionCreationCooldownData.resetWorldState();
        ClaimOverlaySync.resetWorldState();
        XFDynmapIntegration.markDirty();
        XShopService.clearSessions();
        PlayerTraderService.clearSessions();
    }

    private static final class ActiveSave {
        private final World world;
        private final ClowderData data;

        ActiveSave(World world, ClowderData data) {
            this.world = world;
            this.data = data;
        }
    }
}

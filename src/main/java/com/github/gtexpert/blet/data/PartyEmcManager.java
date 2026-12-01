package com.github.gtexpert.blet.data;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.WorldSavedData;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.github.gtexpert.blet.api.TrustLevel;

/**
 * Manages {@link PartyEmcState} instances keyed by Party UUID.
 */
public class PartyEmcManager extends WorldSavedData {

    private static final String DATA_NAME = "blet_party_emc";
    private static final Logger LOGGER = LogManager.getLogger("BLET_PartyEmcManager");

    private final Map<UUID, PartyEmcState> states = new ConcurrentHashMap<>();

    public PartyEmcManager() {
        this(DATA_NAME);
    }

    public PartyEmcManager(String name) {
        super(name);
    }

    public PartyEmcManager(NBTTagCompound compound) {
        super(DATA_NAME);
        readFromNBT(compound);
    }

    public synchronized PartyEmcState getState(UUID partyId) {
        return states.computeIfAbsent(partyId, id -> new PartyEmcState(id, this::markDirty));
    }

    public synchronized PartyEmcState getStateIfExists(UUID partyId) {
        return states.get(partyId);
    }

    public synchronized void removeState(UUID partyId) {
        states.remove(partyId);
        markDirty();
    }

    public synchronized Iterable<UUID> getAllPartyIds() {
        return states.keySet();
    }

    // --- Trust level helpers ---

    /** Gets the EMC trust level for a member. */
    public TrustLevel getEmcLevel(UUID partyId, UUID memberId) {
        PartyEmcState state = states.get(partyId);
        if (state == null) {
            return TrustLevel.BOTH;
        }
        return state.getEmcLevel(memberId);
    }

    /** Sets the EMC trust level for a member. */
    public synchronized void setEmcLevel(UUID partyId, UUID memberId, TrustLevel level) {
        PartyEmcState state = states.get(partyId);
        if (state != null) {
            state.setEmcLevel(memberId, level);
            markDirty();
        }
    }

    /** Checks if a member can deposit EMC. */
    public boolean canDepositEmc(UUID partyId, UUID memberId) {
        PartyEmcState state = states.get(partyId);
        if (state == null) {
            return true;
        }
        return state.canDepositEmc(memberId);
    }

    /** Checks if a member can withdraw EMC. */
    public boolean canWithdrawEmc(UUID partyId, UUID memberId) {
        PartyEmcState state = states.get(partyId);
        if (state == null) {
            return true;
        }
        return state.canWithdrawEmc(memberId);
    }

    /** Gets the knowledge share flag for a member. */
    public boolean isKnowledgeShared(UUID partyId, UUID memberId) {
        PartyEmcState state = states.get(partyId);
        if (state == null) {
            return true;
        }
        return state.isKnowledgeShared(memberId);
    }

    /** Sets the knowledge share flag for a member. */
    public synchronized void setKnowledgeShare(UUID partyId, UUID memberId, boolean share) {
        PartyEmcState state = states.get(partyId);
        if (state != null) {
            state.setKnowledgeShare(memberId, share);
            markDirty();
        }
    }

    @Override
    public synchronized NBTTagCompound writeToNBT(NBTTagCompound compound) {
        NBTTagCompound listTag = new NBTTagCompound();
        int i = 0;
        for (PartyEmcState state : states.values()) {
            listTag.setTag("state_" + i, state.writeToNBT());
            i++;
        }
        compound.setTag("States", listTag);
        compound.setInteger("Count", i);
        return compound;
    }

    @Override
    public synchronized void readFromNBT(NBTTagCompound compound) {
        states.clear();
        NBTTagCompound listTag = compound.getCompoundTag("States");
        int count = compound.getInteger("Count");
        for (int i = 0; i < count; i++) {
            try {
                NBTTagCompound stateTag = listTag.getCompoundTag("state_" + i);
                PartyEmcState state = PartyEmcState.readFromNBT(stateTag, this::markDirty);
                states.put(state.getPartyId(), state);
            } catch (Exception e) {
                LOGGER.warn("Failed to load PartyEmcState for index " + i, e);
            }
        }
    }

    /**
     * Gets or creates the manager for the given server's overworld.
     * Returns null if the server is null.
     */
    public static PartyEmcManager get(MinecraftServer server) {
        if (server == null) return null;
        net.minecraft.world.World overworld = server.getWorld(0);
        if (overworld == null) return null;
        WorldSavedData savedData = overworld.loadData(PartyEmcManager.class, DATA_NAME);
        PartyEmcManager manager;
        if (savedData != null) {
            manager = (PartyEmcManager) savedData;
        } else {
            manager = new PartyEmcManager();
            overworld.setData(DATA_NAME, manager);
        }
        return manager;
    }
}

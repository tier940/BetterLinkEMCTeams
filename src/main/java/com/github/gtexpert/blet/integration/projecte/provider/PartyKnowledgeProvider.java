package com.github.gtexpert.blet.integration.projecte.provider;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.github.gtexpert.blet.data.PartyEmcState;

import moze_intel.projecte.api.capabilities.IKnowledgeProvider;

/**
 * Handles party-level EMC and knowledge storage.
 * <p>
 * This is the party counterpart to {@link PersonalKnowledgeProvider}.
 * It holds a reference to {@link PartyEmcState} from the BLPC party.
 * </p>
 *
 * @see SplitKnowledgeProvider
 * @see PartyEmcState
 */
public final class PartyKnowledgeProvider implements IKnowledgeProvider {

    /** The party EMC state from PartyEmcManager — the single source of truth. */
    @Nullable
    private volatile PartyEmcState partyState;

    /** Supplier for the player's UUID (used for per-member knowledge share checks). */
    private final java.util.function.Supplier<UUID> playerUUIDSupplier;

    public PartyKnowledgeProvider(@NotNull java.util.function.Supplier<UUID> playerUUIDSupplier) {
        this.playerUUIDSupplier = playerUUIDSupplier;
    }

    public PartyKnowledgeProvider(@NotNull UUID playerUUID) {
        this(() -> playerUUID);
    }

    // -- State access --

    /**
     * Updates the reference to the current party state.
     * Called by SplitKnowledgeProvider when the provider is constructed.
     */
    public void setPartyState(@Nullable PartyEmcState partyState) {
        this.partyState = partyState;
    }

    /** Returns the current party state, or null if not in a party. */
    @Nullable
    private PartyEmcState getState() {
        return partyState;
    }

    public boolean isShareEmc() {
        PartyEmcState state = getState();
        return state != null && state.isShareEmc();
    }

    public boolean isShareKnowledge() {
        PartyEmcState state = getState();
        return state != null && state.isShareKnowledge();
    }

    // -- IKnowledgeProvider --

    @Override
    public long getEmc() {
        PartyEmcState state = getState();
        if (state != null) {
            return state.getEmc();
        }
        return 0L;
    }

    @Override
    public void setEmc(long emc) {
        PartyEmcState state = getState();
        if (state != null) {
            state.setEmc(emc);
        }
    }

    /** Sets the EMC value without firing events (used during deserialization). */
    public void setEmcRaw(long emc) {
        PartyEmcState state = getState();
        if (state != null) {
            state.setEmc(emc);
        }
    }

    @Override
    public boolean hasFullKnowledge() {
        PartyEmcState state = getState();
        if (state != null) {
            if (state.isKnowledgeShared(playerUUIDSupplier.get())) {
                return false;
            }
        }
        return false;
    }

    @Override
    public void setFullKnowledge(boolean fullKnowledge) {
        PartyEmcState state = getState();
        if (state != null) {
            // Full knowledge is handled by SplitKnowledgeProvider routing
        }
    }

    @Override
    public void clearKnowledge() {
        // Party knowledge clearing is handled by SplitKnowledgeProvider
    }

    @Override
    public boolean hasKnowledge(@NotNull ItemStack stack) {
        PartyEmcState state = getState();
        if (state != null && state.isKnowledgeShared(playerUUIDSupplier.get())) {
            return false;
        }
        return false;
    }

    @Override
    public void sync(@NotNull EntityPlayerMP player) {
        // Sync is handled by SplitKnowledgeProvider
    }

    @Override
    public @NotNull List<ItemStack> getKnowledge() {
        return java.util.Collections.emptyList();
    }

    @NotNull
    public List<ItemStack> getKnowledgeMut() {
        return java.util.Collections.emptyList();
    }

    @Override
    public @NotNull net.minecraftforge.items.IItemHandlerModifiable getInputAndLocks() {
        return new net.minecraftforge.items.ItemStackHandler(9);
    }

    public void setInputAndLocks(@NotNull net.minecraftforge.items.IItemHandlerModifiable inputLocks) {
        // Input locks are managed by SplitKnowledgeProvider
    }

    public boolean addKnowledge(@NotNull ItemStack stack) {
        // Knowledge routing handled by SplitKnowledgeProvider
        return false;
    }

    @Override
    public boolean removeKnowledge(@NotNull ItemStack stack) {
        return false;
    }

    public void pullKnowledgeFrom(@NotNull IKnowledgeProvider other) {
        // Knowledge sharing handled by SplitKnowledgeProvider
    }

    @Override
    public NBTTagCompound serializeNBT() {
        return new NBTTagCompound();
    }

    @Override
    public void deserializeNBT(NBTTagCompound nbt) {
        // Party-level state is not serialized here; it comes from PartyEmcState
    }
}

package com.github.gtexpert.blet.integration.projecte.provider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.github.gtexpert.blet.api.util.ModLog;

import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.event.PlayerKnowledgeChangeEvent;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.KnowledgeSyncPKT;
import moze_intel.projecte.playerData.Transmutation;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.ItemHelper;

/**
 * Handles personal EMC and knowledge storage for a single player.
 * <p>
 * This is the personal counterpart to {@link PartyKnowledgeProvider}.
 * It stores individual learned items and personal EMC balance.
 * Knowledge changes fire events so ProjectE and other mods are notified.
 * </p>
 *
 * @see SplitKnowledgeProvider
 */
public final class PersonalKnowledgeProvider implements IKnowledgeProvider, ICapabilitySerializable<NBTTagCompound> {

    /** Resource location for the capability. */
    public static final net.minecraft.util.ResourceLocation NAME = new net.minecraft.util.ResourceLocation("projecte",
            "blet_personal_knowledge");

    private static final String TAG_EMC = "transmutationEmc";
    private static final String TAG_KNOWLEDGE = "knowledge";
    private static final String TAG_INPUT_LOCK = "inputlock";
    private static final String TAG_FULL_KNOWLEDGE = "fullknowledge";

    /** The player this provider is attached to. */
    @Nullable
    private final EntityPlayer player;

    /** Personal knowledge list (learned items). */
    private final List<ItemStack> knowledge = new ArrayList<>();

    /** Input locks for the transmutation table. */
    private IItemHandlerModifiable inputLocks;

    /** Personal EMC balance. */
    private long emc;

    /** Whether the player has the Book of Knowledge (full knowledge). */
    private boolean fullKnowledge;

    public PersonalKnowledgeProvider(@Nullable EntityPlayer player) {
        this.player = player;
        this.emc = 0L;
        this.fullKnowledge = false;
    }

    // -- IKnowledgeProvider --

    @Override
    public long getEmc() {
        return emc;
    }

    @Override
    public void setEmc(long emc) {
        this.emc = emc;
    }

    /** Sets the EMC value without firing events (used during deserialization). */
    public void setEmcRaw(long emc) {
        this.emc = emc;
    }

    @Override
    public boolean hasFullKnowledge() {
        return fullKnowledge;
    }

    @Override
    public void setFullKnowledge(boolean fullKnowledge) {
        if (this.fullKnowledge == fullKnowledge) {
            return;
        }
        this.fullKnowledge = fullKnowledge;
        fireChangedEvent();
    }

    @Override
    public void clearKnowledge() {
        ModLog.logger.debug("Clearing personal knowledge for player {}",
                player != null ? player.getName() : "unknown");
        knowledge.clear();
        fullKnowledge = false;
        fireChangedEvent();
    }

    @Override
    public boolean hasKnowledge(@NotNull ItemStack stack) {
        if (fullKnowledge) {
            return true;
        }
        return basicContainsStack(stack);
    }

    @Override
    public void sync(@NotNull EntityPlayerMP player) {
        PacketHandler.sendTo(new KnowledgeSyncPKT(serializeNBT()), player);
    }

    @Override
    public @NotNull List<ItemStack> getKnowledge() {
        if (fullKnowledge) {
            return Transmutation.getCachedTomeKnowledge();
        }
        return Collections.unmodifiableList(knowledge);
    }

    /** Returns a mutable view of the knowledge list (for internal use only). */
    @NotNull
    public List<ItemStack> getKnowledgeMut() {
        return knowledge;
    }

    @Override
    public @NotNull IItemHandlerModifiable getInputAndLocks() {
        return inputLocks;
    }

    /** Sets the input locks (called by SplitKnowledgeProvider). */
    public void setInputAndLocks(@NotNull IItemHandlerModifiable inputLocks) {
        this.inputLocks = inputLocks;
    }

    /** Adds a learned item to this player's personal knowledge. */
    public boolean addKnowledge(@NotNull ItemStack stack) {
        if (fullKnowledge || stack.isEmpty()) {
            return false;
        }

        if (stack.getItem() == ObjHandler.tome) {
            if (!hasKnowledge(stack)) {
                knowledge.add(stack.copy());
            }
            fullKnowledge = true;
            fireChangedEvent();
            return true;
        }

        if (hasKnowledge(stack)) {
            return false;
        }

        ModLog.logger.debug("Adding personal knowledge {} for player {}",
                stack, player != null ? player.getName() : "unknown");
        knowledge.add(stack.copy());
        fireChangedEvent();
        return true;
    }

    @Override
    public boolean removeKnowledge(@NotNull ItemStack stack) {
        boolean changed = false;

        if (stack.getItem() == ObjHandler.tome && fullKnowledge) {
            fullKnowledge = false;
            changed = true;
        }

        if (fullKnowledge) {
            return changed;
        }

        Iterator<ItemStack> iter = knowledge.iterator();
        while (iter.hasNext()) {
            if (ItemHelper.basicAreStacksEqual(stack, iter.next())) {
                iter.remove();
                changed = true;
            }
        }

        if (changed) {
            fireChangedEvent();
        }
        return changed;
    }

    // -- Knowledge pull from another provider --

    /**
     * Pulls all knowledge from another provider into this one (union operation).
     * Used when knowledge sharing is enabled to merge party knowledge into personal.
     */
    public void pullKnowledgeFrom(@NotNull IKnowledgeProvider other) {
        for (ItemStack stack : other.getKnowledge()) {
            if (!stack.isEmpty()) {
                knowledge.add(stack.copy());
            }
        }
        pruneStaleKnowledge();
        pruneDuplicateKnowledge();

        if (other.hasFullKnowledge()) {
            fullKnowledge = true;
        }
        fireChangedEvent();
    }

    // -- ICapabilitySerializable --

    @Override
    public @NotNull NBTTagCompound serializeNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong(TAG_EMC, emc);

        NBTTagList knowledgeList = new NBTTagList();
        for (ItemStack stack : knowledge) {
            knowledgeList.appendTag(stack.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag(TAG_KNOWLEDGE, knowledgeList);

        if (inputLocks != null) {
            tag.setTag(TAG_INPUT_LOCK,
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.writeNBT(inputLocks, null));
        }

        tag.setBoolean(TAG_FULL_KNOWLEDGE, fullKnowledge);
        return tag;
    }

    @Override
    public void deserializeNBT(@NotNull NBTTagCompound nbt) {
        emc = Math.max(0, nbt.getLong(TAG_EMC));
        knowledge.clear();

        NBTTagList knowledgeList = nbt.getTagList(TAG_KNOWLEDGE, 10);
        for (int i = 0; i < knowledgeList.tagCount(); i++) {
            ItemStack stack = new ItemStack(knowledgeList.getCompoundTagAt(i));
            if (!stack.isEmpty()) {
                knowledge.add(stack.copy());
            }
        }

        pruneStaleKnowledge();
        pruneDuplicateKnowledge();

        if (nbt.hasKey(TAG_INPUT_LOCK)) {
            if (inputLocks == null) {
                inputLocks = new ItemStackHandler(9);
            }
            for (int i = 0; i < inputLocks.getSlots(); i++) {
                inputLocks.setStackInSlot(i, ItemStack.EMPTY);
            }
            CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.readNBT(inputLocks, null,
                    nbt.getTagList(TAG_INPUT_LOCK, 10));
        }

        fullKnowledge = nbt.getBoolean(TAG_FULL_KNOWLEDGE);
    }

    @Override
    public boolean hasCapability(@NotNull Capability<?> capability, EnumFacing facing) {
        return capability == ProjectEAPI.KNOWLEDGE_CAPABILITY;
    }

    @Override
    public <T> T getCapability(@NotNull Capability<T> capability, EnumFacing facing) {
        if (capability == ProjectEAPI.KNOWLEDGE_CAPABILITY) {
            return ProjectEAPI.KNOWLEDGE_CAPABILITY.cast(this);
        }
        return null;
    }

    // -- Helpers --

    private void fireChangedEvent() {
        if (player == null) {
            return;
        }
        if (player.world.isRemote) {
            return;
        }
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                new PlayerKnowledgeChangeEvent(player));
    }

    private boolean basicContainsStack(@NotNull ItemStack stack) {
        for (ItemStack s : knowledge) {
            if (ItemHelper.basicAreStacksEqual(s, stack)) {
                return true;
            }
        }
        return false;
    }

    private void pruneDuplicateKnowledge() {
        ItemHelper.removeEmptyTags(knowledge);
        ItemHelper.compactItemListNoStacksize(knowledge);
        for (ItemStack s : knowledge) {
            if (s.getCount() > 1) {
                s.setCount(1);
            }
        }
    }

    private void pruneStaleKnowledge() {
        knowledge.removeIf(stack -> !EMCHelper.doesItemHaveEmc(stack));
    }
}

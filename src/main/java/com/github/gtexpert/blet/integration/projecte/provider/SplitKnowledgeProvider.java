package com.github.gtexpert.blet.integration.projecte.provider;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyProviderRegistry;

import com.github.gtexpert.blet.data.PartyEmcManager;
import com.github.gtexpert.blet.data.PartyEmcState;

import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.network.PacketHandler;
import moze_intel.projecte.network.packets.KnowledgeSyncPKT;
import moze_intel.projecte.playerData.Transmutation;
import moze_intel.projecte.utils.ItemHelper;

/** Resolves the server-side party on demand; NBT saves only personal state. */
public final class SplitKnowledgeProvider implements IKnowledgeProvider, ICapabilitySerializable<NBTTagCompound> {

    private final EntityPlayer player;
    private final PersonalKnowledgeProvider personal;
    private boolean clientDeposit = true;
    private boolean clientWithdraw = true;
    private boolean clientSharedEmc;

    public SplitKnowledgeProvider(EntityPlayer player) {
        this.player = player;
        personal = new PersonalKnowledgeProvider(player);
        personal.setInputAndLocks(new ItemStackHandler(9));
    }

    public static PartyEmcState resolveState(MinecraftServer server, UUID playerId, boolean create) {
        if (server == null || playerId == null) return null;
        UUID partyId = PartyProviderRegistry.getSafe().map(provider -> provider.getEffectiveParty(playerId))
                .filter(party -> party.isMember(playerId)).map(Party::getPartyId).orElse(null);
        if (partyId == null) return null;
        PartyEmcManager manager = PartyEmcManager.get(server);
        if (manager == null) return null;
        return create ? manager.getState(partyId) : manager.getStateIfExists(partyId);
    }

    private PartyEmcState state() {
        return player.world == null || player.world.isRemote ? null :
                resolveState(player.getServer(), player.getUniqueID(), true);
    }

    private PartyEmcState knowledgeState() {
        PartyEmcState state = state();
        return state != null && state.isShareKnowledge() && state.isKnowledgeShared(player.getUniqueID()) ? state :
                null;
    }

    public boolean canDeposit() {
        if (player.world.isRemote) return clientDeposit;
        PartyEmcState state = state();
        return state == null || !state.isShareEmc() || state.canDepositEmc(player.getUniqueID());
    }

    public boolean canWithdraw() {
        if (player.world.isRemote) return clientWithdraw;
        PartyEmcState state = state();
        return state == null || !state.isShareEmc() || state.canWithdrawEmc(player.getUniqueID());
    }

    public boolean usesSharedEmc() {
        if (player.world.isRemote) return clientSharedEmc;
        PartyEmcState state = state();
        return state != null && state.isShareEmc();
    }

    public boolean hasPersonalKnowledge(ItemStack stack) {
        return personal.hasKnowledge(stack);
    }

    @Override
    public long getEmc() {
        PartyEmcState state = state();
        return state != null && state.isShareEmc() ? state.getEmc() : personal.getEmc();
    }

    @Override
    public void setEmc(long balance) {
        if (balance < 0 || balance == getEmc()) return;
        if (balance > getEmc() ? !canDeposit() : !canWithdraw()) return;
        PartyEmcState state = state();
        if (state == null || !state.isShareEmc()) {
            personal.setEmc(balance);
        } else {
            state.setEmc(balance);
        }
    }

    @Override
    public boolean hasFullKnowledge() {
        PartyEmcState state = knowledgeState();
        return personal.hasFullKnowledge() || state != null && state.hasFullKnowledge();
    }

    @Override
    public void setFullKnowledge(boolean fullKnowledge) {
        PartyEmcState state = knowledgeState();
        if (fullKnowledge && !personal.hasFullKnowledge() && state != null) state.grantFullKnowledge();
        personal.setFullKnowledge(fullKnowledge);
    }

    @Override
    public void clearKnowledge() {
        personal.clearKnowledge();
    }

    @Override
    public boolean hasKnowledge(ItemStack stack) {
        PartyEmcState state = knowledgeState();
        return personal.hasKnowledge(stack) || state != null && (state.hasFullKnowledge() ||
                state.getKnowledge().stream().anyMatch(item -> ItemHelper.basicAreStacksEqual(item, stack)));
    }

    @Override
    public boolean addKnowledge(ItemStack stack) {
        if (!personal.addKnowledge(stack)) return false;
        PartyEmcState state = knowledgeState();
        if (state != null) {
            if (stack.getItem() == ObjHandler.tome) state.grantFullKnowledge();
            else state.learn(stack);
        }
        return true;
    }

    @Override
    public boolean removeKnowledge(ItemStack stack) {
        return personal.removeKnowledge(stack);
    }

    @Override
    public List<ItemStack> getKnowledge() {
        if (hasFullKnowledge()) return Transmutation.getCachedTomeKnowledge();
        PartyEmcState state = knowledgeState();
        if (state == null || state.getKnowledge().isEmpty()) return personal.getKnowledge();
        List<ItemStack> result = new ArrayList<>(personal.getKnowledge());
        for (ItemStack stack : state.getKnowledge()) {
            if (!personal.hasKnowledge(stack)) result.add(stack);
        }
        return result;
    }

    @Override
    public IItemHandlerModifiable getInputAndLocks() {
        return personal.getInputAndLocks();
    }

    @Override
    public void sync(EntityPlayerMP recipient) {
        NBTTagCompound tag = serializeNBT();
        PartyEmcState state = knowledgeState();
        if (state != null) {
            NBTTagList list = tag.getTagList("knowledge", 10);
            for (ItemStack stack : state.getKnowledge()) {
                if (!personal.hasKnowledge(stack)) list.appendTag(stack.writeToNBT(new NBTTagCompound()));
            }
            tag.setTag("knowledge", list);
            tag.setBoolean("fullknowledge", hasFullKnowledge());
        }
        tag.setLong("transmutationEmc", getEmc());
        tag.setBoolean("bletDeposit", canDeposit());
        tag.setBoolean("bletWithdraw", canWithdraw());
        tag.setBoolean("bletSharedEmc", usesSharedEmc());
        PacketHandler.sendTo(new KnowledgeSyncPKT(tag), recipient);
    }

    @Override
    public NBTTagCompound serializeNBT() {
        return personal.serializeNBT();
    }

    @Override
    public void deserializeNBT(NBTTagCompound tag) {
        personal.deserializeNBT(tag);
        clientDeposit = !tag.hasKey("bletDeposit") || tag.getBoolean("bletDeposit");
        clientWithdraw = !tag.hasKey("bletWithdraw") || tag.getBoolean("bletWithdraw");
        clientSharedEmc = tag.getBoolean("bletSharedEmc");
        if (player.world != null && player.world.isRemote &&
                player.openContainer instanceof moze_intel.projecte.gameObjs.container.TransmutationContainer table) {
            table.transmutationInventory.updateClientTargets();
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
        return capability == ProjectEAPI.KNOWLEDGE_CAPABILITY;
    }

    @Override
    public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
        return hasCapability(capability, facing) ? ProjectEAPI.KNOWLEDGE_CAPABILITY.cast(this) : null;
    }
}

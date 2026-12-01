package com.github.gtexpert.blet.data;

import java.util.*;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.github.gtexpert.blet.api.TrustLevel;

import moze_intel.projecte.utils.ItemHelper;

/**
 * Holds the persistent ProjectE state for a single Party.
 *
 * <p>
 * EMC is stored as a {@code long} (0..Long.MAX_VALUE) to match ProjectE's
 * {@code IKnowledgeProvider#getEmc()} / {@code setEmc(long)} API.
 * </p>
 *
 * <p>
 * Per-member settings:
 * <ul>
 * <li>EMC: {@code TrustLevel} — DENY, DEPOSIT_ONLY, WITHDRAW_ONLY, BOTH</li>
 * <li>Knowledge: {@code boolean} — shareKnowledge (true=ON, false=OFF)</li>
 * </ul>
 * </p>
 *
 * @see PartyEmcManager
 */
public class PartyEmcState {

    private final UUID partyId;
    private final Runnable markDirty;
    private long emc;
    private long revision;
    private final List<ItemStack> knowledge = new ArrayList<>();
    private boolean fullKnowledge;
    private boolean shareEmc = true;
    private boolean shareKnowledge = true;

    // Per-member EMC trust levels (DENY, DEPOSIT_ONLY, WITHDRAW_ONLY, BOTH)
    private final Map<UUID, TrustLevel> memberEmcLevels = new HashMap<>();

    // Per-member knowledge share flags (true=ON, false=OFF)
    private final Map<UUID, Boolean> memberKnowledgeShares = new HashMap<>();

    public PartyEmcState(UUID partyId) {
        this(partyId, () -> {});
    }

    PartyEmcState(UUID partyId, Runnable markDirty) {
        this.partyId = partyId;
        this.markDirty = markDirty;
    }

    public UUID getPartyId() {
        return partyId;
    }

    public long getEmc() {
        return emc;
    }

    long revision() {
        return revision;
    }

    private void changed() {
        revision++;
        markDirty.run();
    }

    public void setEmc(long emc) {
        if (emc >= 0 && this.emc != emc) {
            this.emc = emc;
            changed();
        }
    }

    public long addEmc(long amount) {
        if (amount <= 0 || amount > Long.MAX_VALUE - emc) {
            return 0;
        }
        setEmc(emc + amount);
        return amount;
    }

    public boolean removeEmc(long amount) {
        if (amount <= 0 || this.emc < amount) {
            return false;
        }
        setEmc(emc - amount);
        return true;
    }

    // --- Sharing flags ---

    public boolean isShareEmc() {
        return shareEmc;
    }

    public void setShareEmc(boolean shareEmc) {
        if (this.shareEmc == shareEmc) return;
        this.shareEmc = shareEmc;
        changed();
    }

    public boolean isShareKnowledge() {
        return shareKnowledge;
    }

    public void setShareKnowledge(boolean shareKnowledge) {
        if (this.shareKnowledge == shareKnowledge) return;
        this.shareKnowledge = shareKnowledge;
        changed();
    }

    // --- Member EMC trust levels ---

    /** Gets the EMC trust level for a specific member. Default is BOTH. */
    public TrustLevel getEmcLevel(UUID memberId) {
        return memberEmcLevels.getOrDefault(memberId, TrustLevel.BOTH);
    }

    /** Sets the EMC trust level for a specific member. */
    public void setEmcLevel(UUID memberId, TrustLevel level) {
        if (getEmcLevel(memberId) == level) return;
        memberEmcLevels.put(memberId, level);
        changed();
    }

    /** Checks if a member can deposit EMC. */
    public boolean canDepositEmc(UUID memberId) {
        return getEmcLevel(memberId).canDeposit();
    }

    /** Checks if a member can withdraw EMC. */
    public boolean canWithdrawEmc(UUID memberId) {
        return getEmcLevel(memberId).canWithdraw();
    }

    public void clearEmcLevel(UUID memberId) {
        if (memberEmcLevels.remove(memberId) != null) changed();
    }

    // --- Member knowledge share flags ---

    /** Gets the knowledge share flag for a specific member. Default is true. */
    public boolean isKnowledgeShared(UUID memberId) {
        return memberKnowledgeShares.getOrDefault(memberId, true);
    }

    /** Sets the knowledge share flag for a specific member. */
    public void setKnowledgeShare(UUID memberId, boolean share) {
        if (isKnowledgeShared(memberId) == share) return;
        memberKnowledgeShares.put(memberId, share);
        changed();
    }

    /** Clears the knowledge share flag for a member. */
    public void clearKnowledgeShare(UUID memberId) {
        if (memberKnowledgeShares.remove(memberId) != null) changed();
    }

    public List<ItemStack> getKnowledge() {
        return Collections.unmodifiableList(knowledge);
    }

    public boolean hasFullKnowledge() {
        return fullKnowledge;
    }

    public void grantFullKnowledge() {
        if (!fullKnowledge) {
            fullKnowledge = true;
            changed();
        }
    }

    public boolean learn(ItemStack stack) {
        if (stack.isEmpty() || fullKnowledge ||
                knowledge.stream().anyMatch(item -> ItemHelper.basicAreStacksEqual(item, stack)))
            return false;
        ItemStack copy = stack.copy();
        copy.setCount(1);
        knowledge.add(copy);
        changed();
        return true;
    }

    // --- NBT ---

    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("PartyId", partyId);
        tag.setLong("Emc", emc);
        tag.setBoolean("ShareEmc", shareEmc);
        tag.setBoolean("ShareKnowledge", shareKnowledge);

        NBTTagList learned = new NBTTagList();
        for (ItemStack stack : knowledge) learned.appendTag(stack.writeToNBT(new NBTTagCompound()));
        tag.setTag("Knowledge", learned);
        tag.setBoolean("FullKnowledge", fullKnowledge);

        // Write per-member EMC trust levels
        NBTTagList emcList = new NBTTagList();
        for (Map.Entry<UUID, TrustLevel> entry : memberEmcLevels.entrySet()) {
            NBTTagCompound memberTag = new NBTTagCompound();
            memberTag.setUniqueId("UUID", entry.getKey());
            memberTag.setString("EmcLevel", entry.getValue().name());
            emcList.appendTag(memberTag);
        }
        tag.setTag("MemberEmcLevels", emcList);

        // Write per-member knowledge share flags
        NBTTagList knowledgeList = new NBTTagList();
        for (Map.Entry<UUID, Boolean> entry : memberKnowledgeShares.entrySet()) {
            NBTTagCompound memberTag = new NBTTagCompound();
            memberTag.setUniqueId("UUID", entry.getKey());
            memberTag.setBoolean("KnowledgeShare", entry.getValue());
            knowledgeList.appendTag(memberTag);
        }
        tag.setTag("MemberKnowledgeShares", knowledgeList);

        return tag;
    }

    public static PartyEmcState readFromNBT(NBTTagCompound tag) {
        return readFromNBT(tag, () -> {});
    }

    static PartyEmcState readFromNBT(NBTTagCompound tag, Runnable markDirty) {
        UUID id = tag.getUniqueId("PartyId");
        PartyEmcState state = new PartyEmcState(id, markDirty);
        state.emc = Math.max(0L, tag.getLong("Emc"));
        state.shareEmc = tag.hasKey("ShareEmc") ? tag.getBoolean("ShareEmc") : true;
        state.shareKnowledge = tag.hasKey("ShareKnowledge") ? tag.getBoolean("ShareKnowledge") : true;

        state.fullKnowledge = tag.getBoolean("FullKnowledge");
        NBTTagList learned = tag.getTagList("Knowledge", 10);
        for (int i = 0; i < learned.tagCount(); i++) {
            ItemStack stack = new ItemStack(learned.getCompoundTagAt(i));
            if (!stack.isEmpty()) state.knowledge.add(stack);
        }

        // Read per-member EMC trust levels
        NBTTagList emcList = tag.getTagList("MemberEmcLevels", 10);
        for (int i = 0; i < emcList.tagCount(); i++) {
            NBTTagCompound memberTag = emcList.getCompoundTagAt(i);
            UUID memberId = memberTag.getUniqueId("UUID");
            String levelName = memberTag.getString("EmcLevel");
            TrustLevel level = TrustLevel.fromName(levelName);
            state.memberEmcLevels.put(memberId, level);
        }

        // Read per-member knowledge share flags
        NBTTagList knowledgeList = tag.getTagList("MemberKnowledgeShares", 10);
        for (int i = 0; i < knowledgeList.tagCount(); i++) {
            NBTTagCompound memberTag = knowledgeList.getCompoundTagAt(i);
            UUID memberId = memberTag.getUniqueId("UUID");
            boolean share = memberTag.getBoolean("KnowledgeShare");
            state.memberKnowledgeShares.put(memberId, share);
        }

        return state;
    }
}

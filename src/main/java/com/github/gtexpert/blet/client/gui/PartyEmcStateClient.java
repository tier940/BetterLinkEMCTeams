package com.github.gtexpert.blet.client.gui;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import com.github.gtexpert.blpc.common.party.ClientPartyCache;

import com.github.gtexpert.blet.api.TrustAction;

public final class PartyEmcStateClient {

    private PartyEmcStateClient() {}

    private static NBTTagCompound snapshot(UUID partyId) {
        Object snapshot = ClientPartyCache.getAddonData("blet", "snapshot");
        if (snapshot instanceof NBTTagCompound tag && partyId != null && tag.hasUniqueId("party") &&
                partyId.equals(tag.getUniqueId("party")))
            return tag;
        return new NBTTagCompound();
    }

    public static long balance(UUID partyId) {
        return snapshot(partyId).getLong("balance");
    }

    public static boolean isShareEnabled(UUID partyId, String setting) {
        NBTTagCompound snapshot = snapshot(partyId);
        return !snapshot.hasKey(setting) || snapshot.getBoolean(setting);
    }

    public static boolean isAllowed(UUID partyId, UUID member, TrustAction action) {
        NBTTagCompound flags = snapshot(partyId).getCompoundTag("members").getCompoundTag(member.toString());
        return !flags.hasKey(action.getNbtKey()) || flags.getBoolean(action.getNbtKey());
    }
}

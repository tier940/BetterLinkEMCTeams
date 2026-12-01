package com.github.gtexpert.blet.mixins.projectex;

import java.util.UUID;

import net.minecraftforge.fml.common.FMLCommonHandler;

import com.github.gtexpert.blpc.api.party.Party;

import com.github.gtexpert.blet.common.network.BLETNetwork;
import com.github.gtexpert.blet.data.PartyEmcState;
import com.github.gtexpert.blet.integration.projecte.provider.SplitKnowledgeProvider;

public final class LinkAccess {

    private LinkAccess() {}

    public static boolean canAccess(UUID player, UUID owner) {
        if (player.equals(owner)) return true;
        if (owner == null) return false;
        Party party = BLETNetwork.currentParty(owner);
        if (party == null || !party.isMember(player)) return false;
        PartyEmcState state = SplitKnowledgeProvider
                .resolveState(FMLCommonHandler.instance().getMinecraftServerInstance(), owner, true);
        // The native GUI exposes both burn input and withdrawal controls.
        return state != null && state.isShareEmc() && state.canDepositEmc(player) && state.canWithdrawEmc(player);
    }
}

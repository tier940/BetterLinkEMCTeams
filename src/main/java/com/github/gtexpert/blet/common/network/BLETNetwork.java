package com.github.gtexpert.blet.common.network;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyProviderRegistry;

import com.github.gtexpert.blet.common.network.message.EmcSyncPKT;
import com.github.gtexpert.blet.common.network.message.ShareSettingAction;
import com.github.gtexpert.blet.data.PartyEmcManager;
import com.github.gtexpert.blet.data.PartyEmcState;

import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;

public final class BLETNetwork {

    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel("blet");

    private BLETNetwork() {}

    public static void init() {
        INSTANCE.registerMessage(EmcSyncPKT.Handler.class, EmcSyncPKT.class, 1, Side.CLIENT);
        INSTANCE.registerMessage(ShareSettingAction.Handler.class, ShareSettingAction.class, 2, Side.SERVER);
    }

    public static Party currentParty(UUID playerId) {
        return PartyProviderRegistry.getSafe().map(provider -> provider.getEffectiveParty(playerId))
                .filter(party -> party.isMember(playerId)).orElse(null);
    }

    public static void syncPlayer(EntityPlayerMP player, Party party) {
        PartyEmcManager manager = PartyEmcManager.get(player.server);
        PartyEmcState state = party == null || manager == null ? null : manager.getStateIfExists(party.getPartyId());
        INSTANCE.sendTo(new EmcSyncPKT(party, state), player);
        IKnowledgeProvider knowledge = player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY, null);
        if (knowledge != null) knowledge.sync(player);
    }
}

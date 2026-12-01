package com.github.gtexpert.blet.data;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import com.github.gtexpert.blpc.api.event.PartyEvent;
import com.github.gtexpert.blpc.api.party.Party;

import com.github.gtexpert.blet.common.network.BLETNetwork;

public class PartyEventListener {

    private final Map<UUID, List<?>> lastSnapshots = new HashMap<>();

    @SubscribeEvent
    public void onPartyDisbandPre(PartyEvent.Pre.Disbanded event) {
        PartyEmcManager manager = PartyEmcManager.get(FMLCommonHandler.instance().getMinecraftServerInstance());
        if (manager == null) return;
        if (hasSharedEmc(manager, event.getPartyId()) ||
                event.getBackingPartyIds().stream().anyMatch(id -> hasSharedEmc(manager, id))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPartyDisbanded(PartyEvent.Post.Disbanded event) {
        PartyEmcManager manager = PartyEmcManager.get(FMLCommonHandler.instance().getMinecraftServerInstance());
        if (manager == null) return;
        manager.removeState(event.getPartyId());
        event.getBackingPartyIds().forEach(manager::removeState);
    }

    private static boolean hasSharedEmc(PartyEmcManager manager, UUID partyId) {
        PartyEmcState state = manager.getStateIfExists(partyId);
        return state != null && state.getEmc() > 0;
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP) lastSnapshots.remove(event.player.getUniqueID());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        PartyEmcManager manager = PartyEmcManager.get(server);
        if (manager == null) return;
        Map<UUID, List<?>> parties = new HashMap<>();
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            UUID playerId = player.getUniqueID();
            Party party = BLETNetwork.currentParty(playerId);
            List<?> snapshot = party == null ? Collections.emptyList() :
                    parties.computeIfAbsent(party.getPartyId(), id -> {
                        PartyEmcState state = manager.getStateIfExists(id);
                        return Arrays.asList(id, new HashSet<>(party.getMemberUUIDs()),
                                state == null ? 0 : state.revision());
                    });
            if (!snapshot.equals(lastSnapshots.put(playerId, snapshot))) BLETNetwork.syncPlayer(player, party);
        }
    }
}

package com.github.gtexpert.blet.client.gui;

import java.util.Collections;
import java.util.UUID;

import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyRole;
import com.github.gtexpert.blpc.client.gui.party.PartyWidgets;
import com.github.gtexpert.blpc.client.gui.party.widget.LiveSearchableList;
import com.github.gtexpert.blpc.common.party.ClientPartyCache;

import com.github.gtexpert.blet.api.TrustAction;
import com.github.gtexpert.blet.common.network.BLETNetwork;
import com.github.gtexpert.blet.common.network.message.ShareSettingAction;

public final class BLETRolePanel {

    private BLETRolePanel() {}

    public static ModularPanel build(UUID playerId, ModularPanel parent) {
        ModularPanel panel = new ModularPanel(PartyWidgets.uniquePanelId("blet_role_panel"));
        panel.size(PartyWidgets.LARGE_W, PartyWidgets.LARGE_H);
        PartyWidgets.addHeader(panel, "blpc.addons.projecte.roles");
        LiveSearchableList<PartyWidgets.MemberEntry> list = new LiveSearchableList<>(entry -> {
            Flow row = Flow.row().widthRel(1f).height(PartyWidgets.BTN_H)
                    .child(PartyWidgets.memberEntryWidget(entry, PartyWidgets.getRoleColor(entry.role))
                            .widthRel(0.40f));
            for (TrustAction action : TrustAction.values()) {
                row.child(PartyWidgets.rowButton(IKey.dynamic(() -> {
                    Party party = ClientPartyCache.getPartyByPlayer(playerId);
                    return IKey.lang("blet.trust." + action.getNbtKey()).get() + (party != null &&
                            PartyEmcStateClient.isAllowed(party.getPartyId(), entry.uuid, action) ? " [+]" : " [-]");
                }), button -> {
                    Party party = ClientPartyCache.getPartyByPlayer(playerId);
                    if (party != null && party.isMember(entry.uuid)) {
                        PartyRole role = party.getRole(playerId);
                        if (role == PartyRole.OWNER || role == PartyRole.ADMIN) {
                            UUID id = party.getPartyId();
                            BLETNetwork.INSTANCE.sendToServer(new ShareSettingAction(id, action.getNbtKey(),
                                    !PartyEmcStateClient.isAllowed(id, entry.uuid, action), entry.uuid));
                        }
                    }
                    return true;
                }).widthRel(0.20f));
            }
            return row;
        }, PartyWidgets.MemberEntry::name, "blpc.party.no_players_online");
        panel.child(PartyWidgets.fillBelowHeader(list.buildContainer()));
        Runnable refresh = () -> {
            Party party = ClientPartyCache.getPartyByPlayer(playerId);
            list.rebuild(party == null ? Collections.emptyList() : PartyWidgets.collectSortedMembers(party, null));
        };
        refresh.run();
        PartyWidgets.addSyncRefreshListener(panel, refresh);
        return panel;
    }
}

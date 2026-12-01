package com.github.gtexpert.blet.client.gui;

import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

import com.cleanroommc.modularui.api.IPanelHandler;
import com.cleanroommc.modularui.api.drawable.IKey;
import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.widgets.ListWidget;
import com.cleanroommc.modularui.widgets.layout.Flow;
import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyRole;
import com.github.gtexpert.blpc.client.gui.party.PartyWidgets;
import com.github.gtexpert.blpc.client.gui.party.widget.ConfirmDialog;
import com.github.gtexpert.blpc.common.party.ClientPartyCache;

import com.github.gtexpert.blet.common.network.BLETNetwork;
import com.github.gtexpert.blet.common.network.message.ShareSettingAction;

/**
 * BLET Addons panel — hub with navigation buttons.
 * <p>
 * Two types of buttons:
 * <ul>
 * <li>{@code Roles} → opens {@link BLETRolePanel} sub-panel</li>
 * <li>{@code Party Share} → shows current state with confirm dialog</li>
 * </ul>
 * </p>
 */
public final class BLETPartyPanel {

    public static final String PANEL_ID = "blet_party_panel";

    private BLETPartyPanel() {}

    /** Builds the Addons hub panel. */
    public static ModularPanel build(UUID playerId) {
        ModularPanel panel = new ModularPanel(PartyWidgets.uniquePanelId(PANEL_ID));
        panel.size(PartyWidgets.STANDARD_W, PartyWidgets.STANDARD_H);
        PartyWidgets.addHeader(panel, "blpc.addons.projecte.title");

        ListWidget<IWidget, ?> list = new ListWidget<>();
        list.widthRel(1f).heightRel(1f);
        list.crossAxisAlignment(com.cleanroommc.modularui.utils.Alignment.CrossAxis.START);

        ArrayList<IWidget> widgets = new ArrayList<>();
        ArrayList<String> searchNames = new ArrayList<>();

        // Button 1: Roles (opens sub-panel)
        ButtonWidget<?> rolesBtn = buildSubPanelButton(panel, "blpc.addons.projecte.roles",
                "blpc.addons.projecte.roles.tooltip",
                () -> BLETRolePanel.build(playerId, panel));
        widgets.add(rolesBtn);
        searchNames.add(IKey.lang("blpc.addons.projecte.roles").get().toLowerCase(Locale.ROOT));
        list.child(rolesBtn);

        // Button 2: Party EMC Share
        ButtonWidget<?> emcBtn = buildShareButton(panel, playerId, "emc",
                "blpc.addons.projecte.party_emc_share",
                "blpc.addons.projecte.party_emc_share.tooltip");
        widgets.add(emcBtn);
        searchNames.add(IKey.lang("blpc.addons.projecte.party_emc_share").get().toLowerCase(Locale.ROOT));
        list.child(emcBtn);

        // Button 3: Party Knowledge Share
        ButtonWidget<?> knowledgeBtn = buildShareButton(panel, playerId, "knowledge",
                "blpc.addons.projecte.party_knowledge_share",
                "blpc.addons.projecte.party_knowledge_share.tooltip");
        widgets.add(knowledgeBtn);
        searchNames.add(IKey.lang("blpc.addons.projecte.party_knowledge_share").get().toLowerCase(Locale.ROOT));
        list.child(knowledgeBtn);

        IWidget content = PartyWidgets.finalizeSearchableList(
                list, widgets, searchNames, "blpc.addons.empty");
        Flow wrapper = PartyWidgets.fillBelowHeader(Flow.column().child(content));
        panel.child(wrapper);
        list.child(IKey.dynamic(() -> {
            Party party = ClientPartyCache.getPartyByPlayer(playerId);
            return party == null ? "" : "EMC: " + PartyEmcStateClient.balance(party.getPartyId());
        }).asWidget());
        return panel;
    }

    private static ButtonWidget<?> buildSubPanelButton(ModularPanel parent, String labelKey,
                                                       String tooltipKey,
                                                       java.util.function.Supplier<ModularPanel> panelFactory) {
        IPanelHandler handler = IPanelHandler.simple(parent, (pp, player) -> panelFactory.get(), true);
        return PartyWidgets.dialogButton(
                IKey.lang(labelKey).alignment(com.cleanroommc.modularui.utils.Alignment.CenterLeft), handler)
                .widthRel(1f)
                .height(PartyWidgets.BTN_H)
                .padding(PartyWidgets.ROW_INDENT, 0, 0, 0);
    }

    /** Builds a share toggle button showing current state. */
    private static ButtonWidget<?> buildShareButton(ModularPanel parent, UUID playerId, String setting,
                                                    String labelKey, String tooltipKey) {
        return PartyWidgets.rowButton(
                IKey.dynamic(() -> {
                    Party party = ClientPartyCache.getPartyByPlayer(playerId);
                    String label = IKey.lang(labelKey).get();
                    return party == null ? label :
                            label + (PartyEmcStateClient.isShareEnabled(party.getPartyId(), setting) ? " [+]" : " [-]");
                }),
                btn -> {
                    Party party = ClientPartyCache.getPartyByPlayer(playerId);
                    if (party == null) {
                        return true;
                    }

                    UUID partyId = party.getPartyId();
                    PartyRole myRole = party.getRole(playerId);
                    if (myRole != PartyRole.OWNER && myRole != PartyRole.ADMIN) {
                        return true;
                    }

                    boolean enabled = PartyEmcStateClient.isShareEnabled(partyId, setting);
                    if (enabled) {
                        // Turn OFF → show confirm dialog
                        ConfirmDialog.show(parent, b -> b
                                .title("blet.confirm.turn_off_" + setting)
                                .message("blet.confirm.turn_off_" + setting + ".message")
                                .yesLabel("blpc.gui.yes")
                                .noLabel("blpc.gui.no")
                                .onConfirm(() -> {
                                    BLETNetwork.INSTANCE.sendToServer(
                                            new ShareSettingAction(partyId, setting, false));
                                }));
                    } else {
                        // Turn ON → apply immediately
                        BLETNetwork.INSTANCE.sendToServer(
                                new ShareSettingAction(partyId, setting, true));
                    }
                    return true;
                });
    }
}

package com.github.gtexpert.blet.common.network.message;

import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyRole;

import com.github.gtexpert.blet.api.TrustAction;
import com.github.gtexpert.blet.api.TrustLevel;
import com.github.gtexpert.blet.data.PartyEmcManager;

class ShareSettingActionTest {

    private final UUID partyId = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();
    private final UUID admin = UUID.randomUUID();
    private final UUID member = UUID.randomUUID();
    private final Party party = new Party(partyId, "Test Party", 0);
    private final PartyEmcManager manager = new PartyEmcManager();

    ShareSettingActionTest() {
        party.addMember(owner, PartyRole.OWNER);
        party.addMember(admin, PartyRole.ADMIN);
        party.addMember(member, PartyRole.MEMBER);
    }

    @Test
    void rejectsUnauthorizedChangesWithoutCreatingState() {
        ShareSettingAction toggle = new ShareSettingAction(partyId, "emc", false);
        assertFalse(toggle.apply(manager, party, member));
        assertFalse(toggle.apply(manager, null, owner));
        assertFalse(new ShareSettingAction(UUID.randomUUID(), "emc", false).apply(manager, party, owner));
        assertFalse(new ShareSettingAction(partyId, "emcDeposit", false, UUID.randomUUID())
                .apply(manager, party, owner));
        assertFalse(new ShareSettingAction(partyId, "emc", false, member).apply(manager, party, owner));
        assertNull(manager.getStateIfExists(partyId));
        assertFalse(manager.isDirty());
    }

    @Test
    void ownerAndAdminCanSetSharingAndIndependentEmcPermissions() {
        assertTrue(new ShareSettingAction(partyId, "emc", false).apply(manager, party, admin));
        assertEquals(0, manager.getState(partyId).getEmc());
        assertFalse(manager.getState(partyId).isShareEmc());
        assertTrue(manager.isDirty());

        assertTrue(changeTrust(TrustAction.EMC_DEPOSIT, false));
        assertEquals(TrustLevel.WITHDRAW_ONLY, manager.getEmcLevel(partyId, member));
        assertTrue(changeTrust(TrustAction.EMC_WITHDRAW, false));
        assertEquals(TrustLevel.DENY, manager.getEmcLevel(partyId, member));
        assertTrue(changeTrust(TrustAction.EMC_DEPOSIT, true));
        assertEquals(TrustLevel.DEPOSIT_ONLY, manager.getEmcLevel(partyId, member));

        party.removeMember(member);
        assertFalse(changeTrust(TrustAction.KNOWLEDGE_SHARE, false));
        assertTrue(manager.isKnowledgeShared(partyId, member));
    }

    private boolean changeTrust(TrustAction action, boolean allowed) {
        return new ShareSettingAction(partyId, action.getNbtKey(), allowed, member).apply(manager, party, owner);
    }
}

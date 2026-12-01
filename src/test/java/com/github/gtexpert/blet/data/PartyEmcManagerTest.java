package com.github.gtexpert.blet.data;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.datafix.DataFixer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.SaveHandler;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.github.gtexpert.blet.api.TrustLevel;

class PartyEmcManagerTest {

    @Test
    void savesSettingsAndSharedTomeAndIgnoresNoOpUpdates() {
        PartyEmcManager manager = new PartyEmcManager();
        UUID partyId = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        PartyEmcState state = manager.getState(partyId);
        state.setShareEmc(false);
        state.setShareKnowledge(false);
        state.setEmcLevel(member, TrustLevel.DEPOSIT_ONLY);
        state.setKnowledgeShare(member, false);
        state.grantFullKnowledge();
        assertTrue(manager.isDirty());
        assertEquals(5, state.revision());
        PartyEmcManager loaded = new PartyEmcManager(manager.writeToNBT(new NBTTagCompound()));
        PartyEmcState restored = loaded.getState(partyId);
        assertFalse(restored.isShareEmc());
        assertFalse(restored.isShareKnowledge());
        assertTrue(restored.canDepositEmc(member));
        assertFalse(restored.canWithdrawEmc(member));
        assertFalse(restored.isKnowledgeShared(member));
        assertTrue(restored.hasFullKnowledge());
        restored.setEmcLevel(member, TrustLevel.DEPOSIT_ONLY);
        restored.grantFullKnowledge();
        assertFalse(loaded.isDirty());
        assertEquals(0, restored.revision());
    }

    @Test
    void savesAndReloadsChangedBalance(@TempDir Path directory) {
        SaveHandler save = new SaveHandler(directory.toFile(), "world", false, new DataFixer(1343));
        MapStorage storage = new MapStorage(save);
        String name = "blet_party_emc";
        UUID partyId = UUID.randomUUID();
        PartyEmcManager manager = new PartyEmcManager(name);
        storage.setData(name, manager);
        PartyEmcState state = manager.getState(partyId);
        state.setEmc(Long.MAX_VALUE);
        assertTrue(manager.isDirty());
        storage.saveAllData();

        MapStorage reopened = new MapStorage(save);
        PartyEmcManager loaded = (PartyEmcManager) reopened.getOrLoadData(PartyEmcManager.class, name);
        assertNotNull(loaded);
        PartyEmcState restored = loaded.getState(partyId);
        assertEquals(Long.MAX_VALUE, restored.getEmc());
        assertEquals(0, restored.addEmc(1));
        restored.setEmc(-1);
        assertEquals(Long.MAX_VALUE, restored.getEmc());
        assertFalse(loaded.isDirty());
        assertTrue(restored.removeEmc(1));
        assertTrue(loaded.isDirty());
        reopened.saveAllData();

        PartyEmcManager reloaded = (PartyEmcManager) new MapStorage(save).getOrLoadData(PartyEmcManager.class, name);
        assertEquals(Long.MAX_VALUE - 1, reloaded.getState(partyId).getEmc());
    }
}

# BLET Developer Guide

This guide documents how to build Addon Mods on top of BetterLinkEMCTeam (BLET), following the BLPC Public API patterns.

## Adding BLET as a Dependency

In your `dependencies.gradle`:

```groovy
implementation rfg.deobf("curse.maven:better-link-emc-teams-XXXXX:YYYYYY")
```

## Getting a Player's Party and EMC

```java
import com.github.gtexpert.blpc.api.party.IPartyProvider;
import com.github.gtexpert.blpc.api.party.Party;
import com.github.gtexpert.blpc.api.party.PartyProviderRegistry;
import com.github.gtexpert.blpc.api.party.PartyRole;
import com.github.gtexpert.blet.api.BLETAmbientAPI;

// Get the player's party
IPartyProvider provider = PartyProviderRegistry.get();
UUID partyId = provider.getPartyId(player.getUniqueID());
Party party = provider.getEffectiveParty(player.getUniqueID());

// Check role
PartyRole role = party.getRole(player.getUniqueID()); // MEMBER, ADMIN, OWNER

// Get effective EMC (personal or party)
long emc = BLETAmbientAPI.getEffectiveEmc((EntityPlayerMP) player);

// Spend party EMC (requires ADMIN+ in party)
boolean spent = BLETAmbientAPI.spendEmc((EntityPlayerMP) player, 1000L);

// Add EMC
BLETAmbientAPI.addEmc((EntityPlayerMP) player, 5000L);

// Get item EMC value
long value = BLETAmbientAPI.getEmcValue(itemStack);
```

## Subscribing to Party Events

```java
import com.github.gtexpert.blpc.api.event.PartyEvent;

@SubscribeEvent
public void onPartyDisbandPre(PartyEvent.Pre.Disbanded event) {
    // Cancel disband if Party EMC > 0
    var manager = PartyEmcManager.get(FMLCommonHandler.instance().getMinecraftServerInstance());
    var state = manager.getStateIfExists(event.getPartyId());
    if (state != null && state.getEmc() > 0) {
        event.setCanceled(true);
    }
}
```

## Creating a BLPC Module

```java
@TModule(
    moduleID = "my_module",
    containerID = "my_mod_id",
    name = "My Module",
    description = "Module description",
    coreModule = false,
    modDependencies = { "projecte" })
public class MyModule implements IModule {

    @Override
    public Logger getLogger() {
        return LogManager.getLogger("MyMod MyModule");
    }

    @Override
    public Set<ResourceLocation> getDependencyUids() {
        return Collections.emptySet();
    }

    @Override
    public void init(FMLInitializationEvent event) {
        // Initialize module
    }

    @Override
    public List<Class<?>> getEventBusSubscribers() {
        return Collections.emptyList();
    }

    @Override
    public boolean processIMC(IMCMessage message) {
        return false;
    }

    // Implement other IModule lifecycle methods with empty bodies
}
```

## Adding a BLPC Addons Panel

```java
import com.github.gtexpert.blpc.api.integration.IntegrationPanelRegistry;
import com.github.gtexpert.blet.client.gui.BLETPartyPanel;

// In your module's init method:
IntegrationPanelRegistry.register(
    "my_mod_id",
    "my_module",
    () -> Mods.MyMod.isModLoaded(),
    (playerUuid) -> new MyPartyPanel());
```

## Key Principles

1. **Always use BLPC Public API** — never access `com.github.gtexpert.blpc.common.*` or internals
2. **No custom roles** — use BLPC's MEMBER/ADMIN/OWNER
3. **No EMC balance changes on membership events** — Join/Leave/Kick = ±0
4. **Use `long` for EMC** — matches ProjectE's API
5. **Register panels via IntegrationPanelRegistry** — don't create your own Party GUI

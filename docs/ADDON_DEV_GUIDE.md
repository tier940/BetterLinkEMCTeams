# BLPC Addon Development Guide

This guide explains how to create an addon for BetterLinkPartyClaim (BLPC).
Addon authors interact with the BLPC API to integrate their mod's features
into the BLPC party management UI and logic.

## 1. Project Setup

### Dependencies

Add the following to your `build.gradle` (GTCEu template):

```groovy
dependencies {
    // BLPC is a required dependency
    runtimeOnly(project(path: ":blpc"))
}
```

Or if using an external JAR:

```groovy
runtimeOnly files('libs/your-blpc-mod.jar')
```

### Mod Dependency

Declare BLPC as a required dependency in your mod's `@Mod` annotation:

```java
@Mod(modid = "yourmod", name = "Your Mod",
     dependencies = "required-after:blpc@>[BLPC_VERSION],")
```

## 2. Core API Entry Point

All addon code starts from `BLPCAPI`:

```java
import com.github.gtexpert.blpc.api.BLPCAPI;

// Get the active party backend
IPartyProvider partyProvider = BLPCAPI.partyProvider();

// Get the module manager (query enabled modules, lifecycle stage)
IModuleManager moduleManager = BLPCAPI.moduleManager();

// Check if a module is enabled
boolean enabled = moduleManager.isModuleEnabled("party_claim");
```

## 3. Party Queries

Use `PartyQueryUtil` for common party queries:

```java
import com.github.gtexpert.blpc.api.util.PartyQueryUtil;

// Get the current player's party ID (null if not in a party)
UUID partyId = PartyQueryUtil.getPartyId(player);

// Get the player's party
Party party = PartyQueryUtil.getParty(player);

// Check if the player is in a party
boolean isInParty = PartyQueryUtil.isInParty(player);

// Get party members
List<PartyMember> members = PartyQueryUtil.getPartyMembers(partyId);

// Check player role in party
PartyRole role = PartyQueryUtil.getRole(player, partyId);
```

## 4. Party State Management

### 4.1 WorldSavedData for Persistent State

Use `PartyEmcState` (or your own `WorldSavedData` subclass) to store
persistent party state across sessions:

```java
import com.github.gtexpert.blpc.common.party.PartyEmcState;

// Get or create party state
World world = player.getEntityWorld();
PartyEmcState state = PartyEmcState.load(world, partyId);

// Save state
state.markDirty();
state.save();
```

### 4.2 Client-Side Cache

Use `ClientPartyCache` for client-side state caching.
Addons should extend or integrate with this cache for client-specific data:

```java
import com.github.gtexpert.blpc.common.party.ClientPartyCache;

// Get cached party data
Party party = ClientPartyCache.getParty(partyId);
```

## 5. UI Integration

### 5.1 Adding a Button to the Addons Hub

Register your addon's panel button in the Addons hub:

```java
import com.github.gtexpert.blpc.client.gui.party.PartyWidgets;
import com.cleanroommc.modularui.widgets.ButtonWidget;
import com.cleanroommc.modularui.api.drawable.IKey;

ButtonWidget<?> myButton = PartyWidgets.dialogButton(
    IKey.lang("yourmod.addon.button").alignment(Alignment.CenterLeft),
    myPanelHandler
).widthRel(1f)
 .height(PartyWidgets.BTN_H)
 .padding(PartyWidgets.ROW_INDENT, 0, 0, 0);
```

### 5.2 Creating a Panel

Use `ModularPanel` from ModularUI for your addon's UI:

```java
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.api.IPanelHandler;

public class MyAddonPanel {

    private MyAddonPanel() {}

    public static ModularPanel build(UUID playerId) {
        UUID partyId = PartyProviderRegistry.getSafe()
            .map(p -> p.getPartyId(playerId)).orElse(null);

        ModularPanel panel = new ModularPanel(
            PartyWidgets.uniquePanelId("my_addon_panel"));
        panel.size(PartyWidgets.STANDARD_W, PartyWidgets.STANDARD_H);

        PartyWidgets.addHeader(panel, "yourmod.addon.title");

        // Add your widgets here...

        return panel;
    }
}
```

### 5.3 Confirmation Dialogs

Use `ConfirmDialog` for actions that require user confirmation:

```java
import com.github.gtexpert.blpc.client.gui.party.widget.ConfirmDialog;
import com.cleanroommc.modularui.api.IPanelHandler;

// Create a panel handler for the dialog
IPanelHandler handler = IPanelHandler.simple(parent, (pp, p) -> {
    return ConfirmDialog.builder(PartyWidgets.uniquePanelId("my_confirm"))
        .title("yourmod.confirm.title")
        .message("yourmod.confirm.message")
        .yesLabel("blpc.gui.yes")
        .noLabel("blpc.gui.no")
        .onConfirm(() -> {
            // User confirmed — perform the action
            performAction();
        })
        .closeParent(false)
        .build(parent);
}, true);

// Open the dialog on the Minecraft render thread
Minecraft.getMinecraft().addScheduledTask(handler::openPanel);
```

## 6. Networking

### 6.1 Sending Packets

Send packets to the server using FML's network handler:

```java
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.common.registry.FMLControlledNamespacedChannel;

// Send to server
ModNetwork.INSTANCE.sendToServer(new MyActionPacket(data));

// Send to a specific player
ModNetwork.INSTANCE.sendTo(new MyActionPacket(data), playerMP);

// Send to all players in the dimension
ModNetwork.INSTANCE.sendToAll(new MyActionPacket(data));
```

### 6.2 Receiving Packets

Register packet handlers in your network initialization:

```java
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;

public class MyActionPacketHandler
    implements IMessageHandler<MyActionPacket, IMessage> {

    @Override
    public IMessage onMessage(MyActionPacket message, MessageContext ctx) {
        EntityPlayerMP player = ctx.getServerHandler().player;
        // Handle the packet on the server thread
        handleAction(player, message.getData());
        return null; // No response packet
    }
}
```

## 7. Events

Listen for party-related events:

```java
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

@SubscribeEvent
public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
    UUID partyId = PartyQueryUtil.getPartyId(event.player);
    if (partyId != null) {
        // Player is in a party — sync addon state
        syncAddonState(event.player, partyId);
    }
}
```

## 8. Conditional Loading

Use `@TModule` for conditional addon loading based on enabled modules:

```java
import com.github.gtexpert.blpc.Tags;

// Load only when party_claim module is enabled
if (BLPCAPI.moduleManager().isModuleEnabled("party_claim")) {
    registerAddon();
}
```

## 9. Integration with ProjectE / ProjectEX

If your addon interacts with EMC or knowledge sharing:

### EMC Integration

```java
import com.github.gtexpert.blet.api.BLETAmbientAPI;

// Get effective EMC (personal or party)
long emc = BLETAmbientAPI.getEffectiveEmc(player);

// Spend EMC
boolean spent = BLETAmbientAPI.spendEmc(player, 1000L);

// Get item EMC value
long value = BLETAmbientAPI.getEmcValue(itemStack);
```

### Knowledge Provider

Use ProjectE's knowledge capability. BLET adds the permitted party Knowledge to reads and records new discoveries in the player's personal Knowledge first. Make changes on the server thread.

```java
import moze_intel.projecte.api.ProjectEAPI;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;

// Access the knowledge provider for a player
IKnowledgeProvider provider = player.getCapability(ProjectEAPI.KNOWLEDGE_CAPABILITY, null);
boolean knowsItem = provider != null && provider.hasKnowledge(itemStack);
if (provider != null && provider.addKnowledge(itemStack)) {
    provider.sync(player);
}
```

## 10. Language Files

Add localization strings in your mod's language files:

```properties
# en_us.lang
yourmod.addon.title=Your Addon
yourmod.addon.button=Your Feature
yourmod.addon.tooltip=Hover text for your button
yourmod.confirm.title=Confirm Action
yourmod.confirm.message=Are you sure you want to do this?
```

```properties
# ja_jp.lang
yourmod.addon.title=アドオン名
yourmod.addon.button=機能
yourmod.addon.tooltip=ツールチップ
yourmod.confirm.title=確認
yourmod.confirm.message=本当に実行しますか？
```

## 11. Best Practices

1. **Always check null**: `PartyProviderRegistry.getSafe()` may return empty
   if no party provider is registered.
2. **Use `addScheduledTask`**: When opening panels or updating UI, always
   schedule on the Minecraft render thread.
3. **Mark state dirty**: When modifying `WorldSavedData`, call `markDirty()`
   and `save()` to persist changes.
4. **Handle disconnects**: Clean up client-side cache entries when the
   player disconnects from a world.
5. **Use BLPC colors**: Use `GuiColors` and `BLPCColors` from BLPC for
   consistent UI theming.
6. **Respect permissions**: Always check the player's role before allowing
   actions that affect other party members.

## 12. API Gaps and Limitations

The following are known gaps in the current BLPC API.
Workarounds are documented where applicable.

| Gap | Workaround |
|-----|-----------|
| No static `ConfirmDialog.show()` method | Use `IPanelHandler.simple(...).openPanel()` pattern |
| No `CycleButtonWidget.onBeforeChange()` hook | Use two separate `ButtonWidget`s for ON/OFF states |
| `ButtonWidget` Generics chaining issues | Use individual method calls instead of chains |
| No addon-specific cache in `ClientPartyCache` | Maintain separate client-side cache class |

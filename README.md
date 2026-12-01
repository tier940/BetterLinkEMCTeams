<h1 align="center">BetterLinkEMCTeams</h1>
<p align="center">
    <img src="https://img.shields.io/badge/Minecraft-1.12.2-informational?style=for-the-badge" alt="Minecraft 1.12.2">
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT License"></a>
</p>

## About

BetterLinkEMCTeams (BLET) is a Minecraft 1.12.2 Forge addon that lets BetterLinkPartyClaim (BLPC) parties share ProjectE EMC and learned items. EMC and Knowledge sharing can be enabled separately.

## Features

### Shared EMC

- Use a shared balance at the ProjectE Transmutation Table when EMC sharing is enabled.
- Personal and party balances stay separate. Joining or leaving a party, or toggling sharing, does not move EMC between balances.
- Party owners and admins can configure deposit and withdrawal permissions independently for each member.
- A party cannot be disbanded while its shared balance is nonzero.

### Shared Knowledge

- When Knowledge sharing is enabled, players can use their own learned items and the party's shared Knowledge.
- Joining a party does not copy previously learned items into its shared Knowledge. Newly learned items are kept personally and can also be shared if the member has permission.
- Leaving a party removes access to its shared Knowledge without removing personally learned items.

### Party Menu

- Press **P** (the default BLPC key), then open **Addons > ProjectE** to view your party's shared EMC balance and sharing settings.
- Party owners and admins can toggle sharing and configure member permissions from the same panel.

### ProjectEX Integration

- EMC Links and Power Flowers respect the owner's party sharing settings, even when the owner is offline.

## Requirements

- Minecraft 1.12.2 with Forge
- **Required:** [BetterLinkPartyClaim](https://www.curseforge.com/minecraft/mc-mods/better-link-party-claim) 0.19.0-beta or newer
- **Required:** [ProjectE](https://www.curseforge.com/minecraft/mc-mods/projecte) (1.12.2 version 1.4.1)
- **Required:** [ModularUI](https://www.curseforge.com/minecraft/mc-mods/modularui) (3.1.6) and [MixinBooter](https://www.curseforge.com/minecraft/mc-mods/mixin-booter) (10.7)
- **Optional:** [ProjectEX](https://www.curseforge.com/minecraft/mc-mods/projectex) (1.2.0.40)

## For Developers

See the [BLPC addon development guide](docs/ADDON_DEV_GUIDE.md) for the party APIs, lifecycle events, and Addons menu integration used by BLET.

## Credits

- Built on the [BetterLinkPartyClaim](https://github.com/GTModpackTeam/BetterLinkPartyClaim) party system and [ProjectE](https://github.com/sinkillerj/ProjectE) transmutation.
- Uses [ModularUI](https://github.com/CleanroomMC/ModularUI) for its in-game settings.

# SlashBlade Reborn — Old Dream Reforged

An unofficial client/server addon for SlashBlade: Resharped, restoring legacy combos, phantom swords, formations, base special attacks, rank, forging, blade breaking and repair while retaining modern damage-protection interfaces.

Previously published as **SEAC SlashBlade Old Dream Reforged**. The repository address and mod ID `slashblade_legacy_compat` remain the same.

| Minecraft | Loader | Development release |
| --- | --- | --- |
| 1.21.1 | NeoForge | [0.3.0-dev.12](https://github.com/rianfalltwilight-lab/seac-slashblade-old-dream-reforged/releases/tag/v0.3.0-dev.12) |
| 1.20.1 | Forge | [0.3.0-dev.17](https://github.com/rianfalltwilight-lab/seac-slashblade-old-dream-reforged/releases/tag/mc1.20.1-forge-v0.3.0-dev.17) |

Install only the matching runtime JAR on both client and server. Remove the previous addon JAR. Sources JARs and source ZIPs are for development; contract probes are not player release assets.

This update fixes a server crash when switching combat mode with F8 and, on 1.20.1, a crash with addon blades that never set a slash art. See the [1.21.1 notes](docs/releases/0.3.0-dev.12.md), [1.20.1 Forge notes](docs/releases/mc1.20.1-forge-0.3.0-dev.17.md) and [validation scope](VALIDATION.md).

## How to play

Each player has their own combat mode. **Legacy mode** uses the 1.7.10 combos, phantom swords, slash arts and rank; **Resharped mode** uses the parent mod's own combat. Legacy is the default, and the choice is saved with the world.

| Action | Default key |
| --- | --- |
| Switch between Legacy and Resharped mode | F8 |
| Lock on to a target (Legacy mode) | Left Shift, can be rebound separately |
| Summon phantom swords (Resharped key) | Middle mouse button |
| Special move (Resharped key) | V |

All of them can be changed under Options → Controls → Key Binds → SlashBlade.

- **Switching modes:** the switch waits for your current action to end. The text above the hotbar says what it is waiting for, such as landing, sheathing or flying swords. Press the key again to cancel.
- **Toggling SB** (Legacy mode): put a blade with the **Power** enchantment on a blade stand and left-click the stand with a Blade Soul Sphere that has no enchantment, slash art or special effect. This toggles between the summoned sword and the summoned blade and uses one sphere.
- **Feeding proud souls** (Legacy mode): left-click a blade stand with a plain soul material; each click uses one. Tiny Proud Soul +100, Proud Soul +200, Blade Soul Ingot and Sphere +400, Crystal and Trapezohedron +500. Spheres toggle SB first; sneak and left-click to always feed.

## Servers and modpacks

Settings live in `slashblade_legacy_compat-server.toml`. The server decides them and syncs them to players.

| Minecraft | Location |
| --- | --- |
| 1.21.1 NeoForge | `config/`; put a copy in a world's `serverconfig/` to override it for that world. In single player you can also open the config screen from the mod list while in a world |
| 1.20.1 Forge | The world's `serverconfig/`; modpacks can ship the file in `defaultconfigs/` for new worlds |

- `defaultCombatMode`: the mode for players who never chose one, `LEGACY` (default) or `MODERN` for Resharped. Applied at login; players who already chose keep their mode.
- `restoreLegacyCombat`: master switch for the legacy system. Turning it off also disables mode switching.
- `restoreLegacyTaunt` and `tauntIgnoredEntities`: the sheathing taunt, and entities it never provokes (iron and snow golems by default).

Operators (permission level 2) can read or set a player's mode. Setting it also waits for the player's current action:

```text
/slashblade_legacy mode get <player>
/slashblade_legacy mode set <players> legacy|modern
```

`defaultCombatMode`, the command, the waiting reasons and the config screen arrive with the next release; dev.12 and dev.17 do not have them.

## Building

The repository root builds Minecraft 1.21.1 with Java 21: `./gradlew --no-daemon build`. Run the isolated development contracts with `./gradlew --no-daemon runContracts`. The [1.20.1 port](ports/1.20.1) has separate build instructions. Exact build inputs are pinned independently of runtime dependency ranges.

Project license: **MIT-and-Third-Party-Licenses**. See [LICENSE.md](LICENSE.md), [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md), [NOTICE](NOTICE), and [AI-GENERATED.md](AI-GENERATED.md). Third-party dependency binaries are not included in the source repository.

[中文](README.md)
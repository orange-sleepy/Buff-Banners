# Buff Banners

Kill enough of a mob to earn its banner. Place the banner and, in the zone around it, you deal more damage to that mob and take less damage from it.

Available for **Fabric** and **NeoForge** on Minecraft **1.21.1**.

## How it works

- **Earn banners by killing mobs.** Every monster has a kill counter per player. Each time you reach the goal (50 kills by default), the mob drops its banner. Your progress shows in the action bar: `Zombie: 37/50`.
- **Rarer mobs need fewer kills.** Witches and Ghasts need 25, Evokers and Ravagers 10, the Warden and Elder Guardian just 1. Bosses don't drop banners.
- **Place the banner** on the ground or on a wall. Every player inside its zone gets **+35% damage** against that mob and takes **35% less damage** from it. A *Banner Buff* icon shows while you are in a zone.
- **Level banners up.** Put banners of the same mob together in a crafting table and their levels add up: I + I = II, II + I = III… up to level V. Higher levels have a bigger zone (16, 24, 32, 40, 48 blocks). The bonus itself stays the same.
- **See the zone.** Hold a buff banner to see the zones of all nearby banners, or look at a placed banner to see its zone.
- **Works with modded mobs.** Banners take their colors from the mob's spawn egg, and each one shows a small picture of its mob, so mobs from other mods get banners automatically.

## Configuration

`config/buffbanners.json` is created on first launch:

| Option | Default | Meaning |
| --- | --- | --- |
| `defaultKillsRequired` | `50` | Kills needed for a banner |
| `killsRequired` | rare mobs listed | Per-mob goal, e.g. `"minecraft:witch": 25`. `0` = no banner |
| `monstersOnly` | `true` | Only monsters give banners (set `false` to include every mob) |
| `damageBonus` | `0.35` | Extra damage dealt (0.35 = +35%) |
| `damageReduction` | `0.35` | Damage taken is reduced by this |
| `baseRadius` | `16` | Zone radius at level I |
| `radiusPerLevel` | `8` | Radius added per level |
| `maxLevel` | `5` | Highest banner level |
| `showKillProgress` | `true` | Show kill progress in the action bar |
| `renderMobEmblem` | `true` | Draw the mob on placed banners (client) |

## Building

Requires Java 21 (Gradle downloads it if missing).

```bash
./gradlew build
```

The jars end up in `fabric/build/libs` and `neoforge/build/libs`.

Run the game: `./gradlew :fabric:runClient` or `./gradlew :neoforge:runClient`.
Run the in-game tests: `./gradlew :fabric:runGametest` and `./gradlew :neoforge:runGameTestServer`.

## Project layout

- `common/`: all the gameplay code, shared by both loaders
- `fabric/`, `neoforge/`: small loader-specific entry points (registration, events, rendering hooks)

Each Minecraft version has its own branch (`1.21.1`, ...).

## License

MIT

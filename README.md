# Buff Banners

Kill enough of a mob to earn its banner. Place the banner and, in the zone around it, you deal more damage to that mob and take less damage from it.

Available for **Fabric** and **NeoForge** on Minecraft **1.21.1**.

## How it works

- **Earn banners by killing mobs.** Every monster has a kill counter per player. Your first banner of a mob takes 50 kills, the next one 100 more, then 150 more, and so on (50, 150, 300, 500… kills in total). Your progress shows in the action bar: `Zombie: 37/100`. Only kills by a real player count, so automatic farms don't earn banners.
- **Rarer mobs need fewer kills.** Witches and Ghasts start at 25, Evokers and Ravagers at 10, the Elder Guardian at 1. Bosses (Ender Dragon, Wither, Warden) don't drop banners.
- **Place the banner** on the ground or on a wall. Like a door, it is two blocks tall, and its hitbox follows its shape. Every player inside its zone gets **+35% damage** against that mob and takes **35% less damage** from it. While you are in a zone, the banner shows next to your status effects (a mob banner is hidden when a group banner already covers it).
- **Level banners up.** Put banners of the same mob together in a crafting table and their levels add up: I + I = II, II + I = III… up to level V. The level shows in the name, like enchanted books: *Zombie Banner II*. Higher levels have a bigger zone (16, 24, 32, 40, 48 blocks). The bonus itself stays the same.
- **Group banners.** Combine 4 banners of *different* mobs from the same group to make a group banner that works against the whole group, at the lowest of their levels. Groups: **Undead**, **Arthropod**, **Illager** and **Nether**. Group banners level up like the others. Groups are entity type tags (`<namespace>:banner_groups/<name>`), so datapacks can add mobs or new groups.
- **See the zone.** Look at a placed banner to see its zone. Hold a banner to see where its mobs are already covered (same mob or a group containing it), merged into one outline, plus a preview of the zone it would have where you aim.
- **Check your progress** with `/buffbanners kills` (operators can add a player name).
- **Levels at a glance:** the level shows in gold in the corner of the item slot.
- **[Jade](https://modrinth.com/mod/jade) support:** look at a placed banner to see its mob, level, zone and bonuses.
- **Works with modded mobs.** Each banner shows a small picture of its mob. Vanilla mobs have hand-picked colors; mobs from other mods get banners automatically, colored from their spawn egg (or from the config).

## Configuration

`config/buffbanners.json` is created on first launch:

| Option | Default | Meaning |
| --- | --- | --- |
| `defaultKillsRequired` | `50` | Kills needed for the first banner |
| `increasingKillGoal` | `true` | Each new banner needs more kills (50, +100, +150…). `false` = one every 50 |
| `killsRequired` | rare mobs listed | Per-mob goal, e.g. `"minecraft:witch": 25`. `0` = no banner |
| `fakePlayerKillsCount` | `false` | Whether kills by mod machines acting as players (e.g. Create deployers) count |
| `monstersOnly` | `true` | Only monsters give banners (set `false` to include every mob) |
| `damageBonus` | `0.35` | Extra damage dealt (0.35 = +35%) |
| `damageReduction` | `0.35` | Damage taken is reduced by this |
| `baseRadius` | `16` | Zone radius at level I |
| `radiusPerLevel` | `8` | Radius added per level |
| `groupBannerIngredients` | `4` | Different mob banners needed for a group banner |
| `maxLevel` | `5` | Highest banner level |
| `showKillProgress` | `true` | Show kill progress in the action bar |
| `renderMobEmblem` | `true` | Draw the mob on placed banners (client) |
| `showBannerHud` | `true` | Show active banners next to the status effects (client) |
| `hudMaxIcons` | `5` | Most banner icons shown at once; the last slot then shows "+N" (client) |
| `bannerColors` | empty | Colors per mob, e.g. `"mymod:goblin": ["#4C8A3A", "#2B3A1E"]` (client) |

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

<p align="center"><img src="media/icon.png" width="128" alt="Buff Banners icon"></p>

# Buff Banners

Kill enough of a mob and it drops its banner. Put the banner down and anyone standing near it hits that mob harder and takes less damage from it. Same idea as the banners in Terraria.

This branch: Minecraft 1.21.2 and 1.21.3 on Fabric, 1.21.3 on NeoForge. Other versions are listed on the [main branch](https://github.com/orange-sleepy/Buff-Banners).

## How it plays

Every player has their own kill count for each mob. Your first zombie banner drops after 50 zombie kills, the next one after 100 more, then 150 more, and so on, so a mob farm won't bury you in banners. Tougher mobs need fewer kills (an Evoker takes 10, an Elder Guardian just 1) and bosses don't have banners at all. `/buffbanners kills` shows where you're at.

Inside a banner's area you deal 35% more damage to its mob and take 35% less from it. The area is a cube reaching 16 blocks around the banner. Two banners of the same mob in a crafting table make a level II banner with a bigger area, and you can keep going up to level V (48 blocks). The level only changes the size of the area, not the bonus.

Four banners of different undead mobs make an Undead banner that works on all of them. Same thing for arthropods, illagers and Nether mobs.

Hold a banner to see which areas already cover its mob and how far the new one would reach. With Jade installed, looking at a banner tells you its area.

Mobs from other mods get banners too, colored after their spawn egg.

## Config

`config/buffbanners.json`, created the first time you start the game.

| Option | Default | |
| --- | --- | --- |
| `defaultKillsRequired` | `50` | Kills for the first banner of a mob |
| `increasingKillGoal` | `true` | Each banner after that needs more kills (+100, +150...). Set to `false` for one every 50 |
| `killsRequired` | | Per-mob values, e.g. `"minecraft:witch": 25`. `0` means no banner |
| `monstersOnly` | `true` | Only hostile mobs have banners |
| `fakePlayerKillsCount` | `false` | Count kills made by machines from other mods (Create deployers...) |
| `damageBonus` | `0.35` | Extra damage against the banner's mob |
| `damageReduction` | `0.35` | Less damage taken from it |
| `baseRadius` | `16` | Area at level I |
| `radiusPerLevel` | `8` | Added per level |
| `maxLevel` | `5` | |
| `groupBannerIngredients` | `4` | Different mob banners needed for a group banner |
| `showKillProgress` | `true` | Kill progress in the action bar |
| `renderMobEmblem` | `true` | Draw the mob on placed banners |
| `showBannerHud` | `true` | Show the banners you're standing near, next to your effects |
| `hudMaxIcons` | `5` | |
| `bannerColors` | | Custom colors, e.g. `"mymod:goblin": ["#4C8A3A", "#2B3A1E"]` |

## Datapacks

Groups are entity type tags in `data/<namespace>/tags/entity_type/banner_groups/`. Add mobs to an existing group or make a new one. Give it a name with the lang key `banner_group.<namespace>.<name>`.

## Building

Needs Java 21.

```bash
./gradlew build
```

Jars end up in `fabric/build/libs` and `neoforge/build/libs`. `./gradlew :fabric:runClient` or `:neoforge:runClient` starts the game, and `:fabric:runGametest` / `:neoforge:runGameTestServer` runs the tests.

`common/` has almost all the code. `fabric/` and `neoforge/` only hook it into each loader.

## License

MIT

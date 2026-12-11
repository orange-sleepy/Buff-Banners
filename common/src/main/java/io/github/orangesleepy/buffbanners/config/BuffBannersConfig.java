package io.github.orangesleepy.buffbanners.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.orangesleepy.buffbanners.BuffBanners;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Settings stored in config/buffbanners.json. Fields are public so Gson can fill them;
 * a missing field keeps the default written here.
 */
public final class BuffBannersConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static BuffBannersConfig instance = new BuffBannersConfig();

    /** Kills needed for the first banner, for any monster not listed in {@link #killsRequired}. */
    public int defaultKillsRequired = 50;

    /**
     * When true, each new banner of a mob needs more kills than the last: with a goal of 50,
     * the 1st banner takes 50 kills, the 2nd 100 more, the 3rd 150 more (50, 150, 300, 500... in total).
     * When false, a banner drops every 50 kills.
     */
    public boolean increasingKillGoal = true;

    /** Per-mob kills needed. 0 or less means this mob never drops a banner. */
    public Map<String, Integer> killsRequired = defaultKillOverrides();

    /**
     * When true, only mobs in the "monster" category (and the mobs listed above) give banners.
     * When false, every living mob except players does.
     */
    public boolean monstersOnly = true;

    /**
     * Whether kills by mod machines acting as players (Create deployers and the like) count.
     * Off by default so automated farms can't earn banners.
     */
    public boolean fakePlayerKillsCount = false;

    /** Extra damage dealt to the banner's mob: 0.35 = +35 %. */
    public double damageBonus = 0.35;

    /** Damage taken from the banner's mob is reduced by this: 0.35 = -35 %. */
    public double damageReduction = 0.35;

    /** Radius in blocks of a level 1 banner. */
    public int baseRadius = 16;

    /** Blocks added to the radius for each level above 1. */
    public int radiusPerLevel = 8;

    /** Different mob banners of one group needed to craft that group's banner. */
    public int groupBannerIngredients = 4;

    /** Highest level reachable by combining banners. */
    public int maxLevel = 5;

    /** Show "Zombie: 12/50" in the action bar after each kill. */
    public boolean showKillProgress = true;

    /** Client: draw a small picture of the mob on placed banners. */
    public boolean renderMobEmblem = true;

    /** Client: show an icon for each banner zone you are in, next to the status effects. */
    public boolean showBannerHud = true;

    /** Client: most banner icons shown at once next to the status effects; the last slot then shows "+N". */
    public int hudMaxIcons = 5;

    /** Client: banner colors per mob, as ["#cloth", "#trim"], e.g. "mymod:goblin": ["#4C8A3A", "#2B3A1E"]. */
    public Map<String, List<String>> bannerColors = new LinkedHashMap<>();

    public static BuffBannersConfig get() {
        return instance;
    }

    public static void load(Path file) {
        BuffBannersConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                loaded = GSON.fromJson(reader, BuffBannersConfig.class);
            } catch (IOException | JsonParseException e) {
                BuffBanners.LOGGER.error("Could not read {}, using default settings", file, e);
            }
        }
        if (loaded == null) {
            loaded = new BuffBannersConfig();
        }
        if (loaded.killsRequired == null) {
            loaded.killsRequired = new LinkedHashMap<>();
        }
        if (loaded.bannerColors == null) {
            loaded.bannerColors = new LinkedHashMap<>();
        }
        loaded.maxLevel = Math.max(1, loaded.maxLevel);
        instance = loaded;
        save(file);
    }

    private static void save(Path file) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            BuffBanners.LOGGER.error("Could not write {}", file, e);
        }
    }

    /** Kills needed to earn a banner of this mob, or 0 if it has no banner. */
    public int killsRequired(EntityType<?> type) {
        if (type == EntityType.PLAYER) {
            return 0;
        }
        Integer override = killsRequired.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        if (override != null) {
            return Math.max(0, override);
        }
        if (monstersOnly && type.getCategory() != MobCategory.MONSTER) {
            return 0;
        }
        if (type.getCategory() == MobCategory.MISC) {
            return 0;
        }
        return Math.max(0, defaultKillsRequired);
    }

    /** Total kills of a mob at which the n-th banner (counting from 1) drops. */
    public long killsForBanner(int required, int n) {
        return increasingKillGoal ? (long) required * n * (n + 1) / 2 : (long) required * n;
    }

    /** How many banners of a mob were earned before reaching {@code totalKills} (exclusive). */
    public int bannersEarnedBefore(int required, long totalKills) {
        if (totalKills <= 1) {
            return 0;
        }
        long previous = totalKills - 1;
        int n = increasingKillGoal
                ? (int) Math.floor((Math.sqrt(8.0 * previous / required + 1.0) - 1.0) / 2.0)
                : (int) (previous / required);
        // Fix floating-point rounding either way.
        n = Math.max(0, n);
        while (n > 0 && killsForBanner(required, n) >= totalKills) {
            n--;
        }
        while (killsForBanner(required, n + 1) < totalKills) {
            n++;
        }
        return n;
    }

    public int radiusForLevel(int level) {
        int clamped = Math.max(1, Math.min(level, maxLevel));
        return Math.max(1, baseRadius + (clamped - 1) * radiusPerLevel);
    }

    private static Map<String, Integer> defaultKillOverrides() {
        Map<String, Integer> map = new LinkedHashMap<>();
        // Uncommon mobs
        map.put("minecraft:witch", 25);
        map.put("minecraft:vindicator", 25);
        map.put("minecraft:ghast", 25);
        map.put("minecraft:wither_skeleton", 25);
        map.put("minecraft:shulker", 25);
        map.put("minecraft:breeze", 25);
        map.put("minecraft:hoglin", 25);
        map.put("minecraft:zombie_villager", 25);
        // Rare mobs
        map.put("minecraft:evoker", 10);
        map.put("minecraft:ravager", 10);
        map.put("minecraft:piglin_brute", 10);
        map.put("minecraft:zoglin", 10);
        map.put("minecraft:endermite", 10);
        map.put("minecraft:illusioner", 5);
        // Mini-bosses
        map.put("minecraft:elder_guardian", 1);
        map.put("minecraft:giant", 1);
        // Bosses: no banner
        map.put("minecraft:warden", 0);
        map.put("minecraft:ender_dragon", 0);
        map.put("minecraft:wither", 0);
        return map;
    }
}

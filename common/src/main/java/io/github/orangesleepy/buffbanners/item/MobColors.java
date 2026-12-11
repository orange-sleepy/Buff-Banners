package io.github.orangesleepy.buffbanners.item;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Banner colors: cloth (tint 0) and trim (tint 1).
 * Vanilla mobs use hand-picked pairs; other mobs use their spawn egg's main color
 * with a darker or lighter shade of it for the trim, so the two always match.
 */
public final class MobColors {
    private static final Map<String, int[]> VANILLA = new HashMap<>();
    private static final Map<String, int[]> GROUPS = new HashMap<>();

    static {
        vanilla("blaze", 0xE8A317, 0x8A4B0F);
        vanilla("bogged", 0x6B7A4A, 0xCFC8AA);
        vanilla("breeze", 0x9FB4E8, 0x4E4F9A);
        vanilla("cave_spider", 0x1F5E66, 0xB22222);
        vanilla("creeper", 0x4CAF3F, 0x1E3D1A);
        vanilla("drowned", 0x3F8F86, 0x24525C);
        vanilla("elder_guardian", 0xCFC6A6, 0x6E5A8A);
        vanilla("enderman", 0x2A1F33, 0xC35BE0);
        vanilla("endermite", 0x3B2A4D, 0x9A6BC0);
        vanilla("evoker", 0x4B5052, 0xC9A646);
        vanilla("ghast", 0xEDEDED, 0x8C8C8C);
        vanilla("giant", 0x2A9D9D, 0x5E8A4A);
        vanilla("guardian", 0x5E9C8C, 0xD9822B);
        vanilla("hoglin", 0xB0705A, 0x5C3A2A);
        vanilla("husk", 0xC2A672, 0x6E5838);
        vanilla("illusioner", 0x2E5C9A, 0x9A9DA0);
        vanilla("magma_cube", 0xD9531E, 0x3A1F1A);
        vanilla("phantom", 0x46528A, 0x9FC0D8);
        vanilla("piglin", 0xD99A8A, 0xC9A23A);
        vanilla("piglin_brute", 0x8A5A4A, 0xD4AF37);
        vanilla("pillager", 0x5F6466, 0x2F3A4A);
        vanilla("ravager", 0x6E6A66, 0x3B3633);
        vanilla("shulker", 0x9A6C9A, 0xE8DCC8);
        vanilla("silverfish", 0x8C8C8C, 0x4F4F4F);
        vanilla("skeleton", 0xD6D6D6, 0x6E6E6E);
        vanilla("slime", 0x7CC46A, 0x3E7A35);
        vanilla("spider", 0x3A332D, 0xB3241E);
        vanilla("stray", 0xA9C1C4, 0x4E6A72);
        vanilla("vex", 0xA6B8C8, 0x5C6E80);
        vanilla("vindicator", 0x5F6466, 0x2E6E6A);
        vanilla("warden", 0x0F3A45, 0x3FD3D9);
        vanilla("witch", 0x513669, 0x8BB04A);
        vanilla("wither_skeleton", 0x2B2B2B, 0x6A6A6A);
        vanilla("zoglin", 0xC97A7A, 0x5E4A3A);
        vanilla("zombie", 0x2A9D9D, 0x5E8A4A);
        vanilla("zombie_villager", 0x5A4A3A, 0x6E9A50);
        vanilla("zombified_piglin", 0xD98C8C, 0x5A7A3A);

        GROUPS.put("buffbanners:undead", new int[]{0x4F6B4A, 0xD6D2C4});
        GROUPS.put("buffbanners:arthropods", new int[]{0x3A2E26, 0xB3241E});
        GROUPS.put("buffbanners:illagers", new int[]{0x4B5052, 0xC9A646});
        GROUPS.put("buffbanners:nether", new int[]{0x7A1E1E, 0xE8A317});
    }

    private MobColors() {
    }

    private static void vanilla(String path, int cloth, int trim) {
        VANILLA.put("minecraft:" + path, new int[]{cloth, trim});
    }

    /** RGB color for tint 0 (cloth) or 1 (trim). */
    public static int color(BannerData data, int tintIndex) {
        int index = tintIndex == 0 ? 0 : 1;
        String id = data.target().toString();

        List<String> custom = BuffBannersConfig.get().bannerColors.get(id);
        if (custom != null && custom.size() == 2) {
            Integer parsed = parseHex(custom.get(index));
            if (parsed != null) {
                return parsed;
            }
        }

        int[] pair = (data.group() ? GROUPS : VANILLA).get(id);
        if (pair != null) {
            return pair[index];
        }

        int cloth = data.entityType()
                .map(SpawnEggItem::byId)
                .map(egg -> egg.getColor(0) & 0xFFFFFF)
                .orElseGet(() -> Mth.hsvToRgb((data.target().hashCode() & 0xFF) / 255.0F, 0.5F, 0.7F) & 0xFFFFFF);
        return index == 0 ? cloth : shade(cloth);
    }

    public static int color(EntityType<?> type, int tintIndex) {
        return color(BannerData.of(type, 1), tintIndex);
    }

    /**
     * Color for the banner's name: the brighter of its two colors, lightened if needed
     * so it stays readable on the dark tooltip background.
     */
    public static int textColor(BannerData data) {
        int cloth = color(data, 0);
        int trim = color(data, 1);
        int rgb = luminance(cloth) >= luminance(trim) ? cloth : trim;
        float lum = luminance(rgb);
        if (lum >= 0.5F) {
            return rgb;
        }
        float mix = (0.5F - lum) / (1.0F - lum);
        int r = FastColor.ARGB32.red(rgb), g = FastColor.ARGB32.green(rgb), b = FastColor.ARGB32.blue(rgb);
        return FastColor.ARGB32.color(0, r + (int) ((255 - r) * mix), g + (int) ((255 - g) * mix),
                b + (int) ((255 - b) * mix)) & 0xFFFFFF;
    }

    private static float luminance(int rgb) {
        return (0.299F * FastColor.ARGB32.red(rgb) + 0.587F * FastColor.ARGB32.green(rgb)
                + 0.114F * FastColor.ARGB32.blue(rgb)) / 255.0F;
    }

    /** Darker version of a light color, lighter version of a dark one. */
    private static int shade(int rgb) {
        int r = FastColor.ARGB32.red(rgb);
        int g = FastColor.ARGB32.green(rgb);
        int b = FastColor.ARGB32.blue(rgb);
        float luminance = (0.299F * r + 0.587F * g + 0.114F * b) / 255.0F;
        if (luminance > 0.4F) {
            return FastColor.ARGB32.color(0, (int) (r * 0.5F), (int) (g * 0.5F), (int) (b * 0.5F)) & 0xFFFFFF;
        }
        return FastColor.ARGB32.color(0, r + (int) ((255 - r) * 0.55F), g + (int) ((255 - g) * 0.55F),
                b + (int) ((255 - b) * 0.55F)) & 0xFFFFFF;
    }

    private static Integer parseHex(String value) {
        try {
            String hex = value.startsWith("#") ? value.substring(1) : value;
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

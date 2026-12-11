package io.github.orangesleepy.buffbanners.item;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.SpawnEggItem;

/** Banner colors: taken from the mob's spawn egg, so mobs from other mods get colors too. */
public final class MobColors {
    private MobColors() {
    }

    /** RGB color for tint 0 (cloth) or 1 (trim). */
    public static int color(BannerData data, int tintIndex) {
        EntityType<?> type = data.entityType().orElse(null);
        if (type != null) {
            SpawnEggItem egg = SpawnEggItem.byId(type);
            if (egg != null) {
                return egg.getColor(tintIndex) & 0xFFFFFF;
            }
        }
        // No spawn egg: derive stable colors from the mob's id.
        int hash = data.entity().hashCode();
        int base = hsvToRgb((hash & 0xFF) / 255f, 0.55f, 0.75f);
        int accent = hsvToRgb(((hash >> 8) & 0xFF) / 255f, 0.6f, 0.45f);
        return tintIndex == 0 ? base : accent;
    }

    public static int color(EntityType<?> type, int tintIndex) {
        return color(BannerData.of(type, 1), tintIndex);
    }

    private static int hsvToRgb(float h, float s, float v) {
        return net.minecraft.util.Mth.hsvToRgb(h, s, v) & 0xFFFFFF;
    }

}

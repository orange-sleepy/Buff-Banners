package io.github.orangesleepy.buffbanners.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Shown in the HUD while the player stands in a banner zone. The bonus itself is applied on damage. */
public class BannerBuffEffect extends MobEffect {
    public BannerBuffEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE8B33C);
    }
}

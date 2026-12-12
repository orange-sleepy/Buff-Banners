package io.github.orangesleepy.buffbanners.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.orangesleepy.buffbanners.BuffBanners;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Item tint for banners: {@code index} 0 is the cloth color, 1 the trim. Used in items/buff_banner.json. */
public record BannerTint(int index) implements ItemTintSource {
    public static final ResourceLocation ID = BuffBanners.id("banner");
    public static final MapCodec<BannerTint> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.fieldOf("index").forGetter(BannerTint::index)
    ).apply(instance, BannerTint::new));

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity) {
        return BuffBannersClient.itemColor(stack, index);
    }

    @Override
    public MapCodec<BannerTint> type() {
        return MAP_CODEC;
    }
}

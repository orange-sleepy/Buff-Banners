package io.github.orangesleepy.buffbanners.mixin.client;

import io.github.orangesleepy.buffbanners.client.BuffBannersClient;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    /** Draws a banner's level on its slot, after the stack count and durability bar. */
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void buffbanners$drawBannerLevel(Font font, ItemStack stack, int x, int y, @Nullable String text, CallbackInfo ci) {
        BuffBannersClient.drawItemLevel((GuiGraphics) (Object) this, font, stack, x, y);
    }
}

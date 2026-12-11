package io.github.orangesleepy.buffbanners.recipe;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Two or more banners of the same mob, anywhere in the crafting grid, make one banner
 * whose level is the sum of theirs (I + I = II, II + I = III, ...), up to the max level.
 */
public class BannerCombineRecipe extends CustomRecipe {
    public BannerCombineRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return combine(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        BannerData result = combine(input);
        if (result == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(ModContent.BUFF_BANNER_ITEM);
        stack.set(ModContent.BANNER_DATA, result);
        return stack;
    }

    private static @Nullable BannerData combine(CraftingInput input) {
        ResourceLocation entity = null;
        int levelSum = 0;
        int count = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            BannerData data = stack.get(ModContent.BANNER_DATA);
            if (!stack.is(ModContent.BUFF_BANNER_ITEM) || data == null) {
                return null;
            }
            if (entity == null) {
                entity = data.entity();
            } else if (!entity.equals(data.entity())) {
                return null;
            }
            levelSum += data.level();
            count++;
        }
        if (count < 2 || levelSum > BuffBannersConfig.get().maxLevel) {
            return null;
        }
        return new BannerData(entity, levelSum);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModContent.BANNER_COMBINE;
    }
}

package io.github.orangesleepy.buffbanners.recipe;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BannerGroups;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Two crafting-table recipes for banners, anywhere in the grid:
 * <ul>
 *   <li>Banners of the same mob (or the same group) make one banner whose level is the sum
 *       of theirs (I + I = II, II + I = III...), up to the max level.</li>
 *   <li>Banners of different mobs from the same group (4 by default) make that group's banner,
 *       at the lowest of their levels.</li>
 * </ul>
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

    public static @Nullable BannerData combine(CraftingInput input) {
        List<BannerData> banners = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            BannerData data = stack.get(ModContent.BANNER_DATA);
            if (!stack.is(ModContent.BUFF_BANNER_ITEM) || data == null) {
                return null;
            }
            banners.add(data);
        }
        if (banners.size() < 2) {
            return null;
        }
        BannerData merged = mergeSame(banners);
        return merged != null ? merged : makeGroup(banners);
    }

    private static @Nullable BannerData mergeSame(List<BannerData> banners) {
        BannerData first = banners.get(0);
        int levelSum = 0;
        for (BannerData data : banners) {
            if (data.group() != first.group() || !data.target().equals(first.target())) {
                return null;
            }
            levelSum += data.level();
        }
        return levelSum <= BuffBannersConfig.get().maxLevel ? first.withLevel(levelSum) : null;
    }

    private static @Nullable BannerData makeGroup(List<BannerData> banners) {
        Set<EntityType<?>> mobs = new HashSet<>();
        int lowestLevel = Integer.MAX_VALUE;
        for (BannerData data : banners) {
            EntityType<?> type = data.entityType().orElse(null);
            if (type == null || !mobs.add(type)) {
                return null; // group banners and duplicate mobs don't count
            }
            lowestLevel = Math.min(lowestLevel, data.level());
        }
        for (ResourceLocation group : BannerGroups.all()) {
            if (BannerGroups.ingredientsNeeded(group) == mobs.size()
                    && mobs.stream().allMatch(type -> BannerGroups.contains(group, type))) {
                return BannerData.ofGroup(group, lowestLevel);
            }
        }
        return null;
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

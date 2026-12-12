package io.github.orangesleepy.buffbanners.registry;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.block.BuffBannerBlock;
import io.github.orangesleepy.buffbanners.block.BuffBannerBlockEntity;
import io.github.orangesleepy.buffbanners.block.WallBuffBannerBlock;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BannerGroups;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import io.github.orangesleepy.buffbanners.recipe.BannerCombineRecipe;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Everything the mod adds. Each loader calls the register methods in its own way,
 * blocks first, then the rest.
 */
public final class ModContent {
    public static DataComponentType<BannerData> BANNER_DATA;
    public static Block BUFF_BANNER;
    public static Block WALL_BUFF_BANNER;
    public static BuffBannerItem BUFF_BANNER_ITEM;
    public static BlockEntityType<BuffBannerBlockEntity> BUFF_BANNER_BLOCK_ENTITY;
    public static RecipeSerializer<BannerCombineRecipe> BANNER_COMBINE;

    private ModContent() {
    }

    public static void registerComponents(Registrar<DataComponentType<?>> r) {
        BANNER_DATA = DataComponentType.<BannerData>builder()
                .persistent(BannerData.CODEC)
                .networkSynchronized(BannerData.STREAM_CODEC)
                .build();
        r.register(BuffBanners.id("banner"), BANNER_DATA);
    }

    public static void registerBlocks(Registrar<Block> r) {
        ResourceLocation standing = BuffBanners.id("buff_banner");
        ResourceLocation wall = BuffBanners.id("wall_buff_banner");
        BUFF_BANNER = new BuffBannerBlock(bannerProperties(standing));
        // The wall banner shares the standing banner's name.
        WALL_BUFF_BANNER = new WallBuffBannerBlock(bannerProperties(wall).overrideDescription("block.buffbanners.buff_banner"));
        r.register(standing, BUFF_BANNER);
        r.register(wall, WALL_BUFF_BANNER);
    }

    public static void registerItems(Registrar<Item> r) {
        ResourceLocation id = BuffBanners.id("buff_banner");
        BUFF_BANNER_ITEM = new BuffBannerItem(BUFF_BANNER, WALL_BUFF_BANNER, new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, id))
                .useBlockDescriptionPrefix()
                .stacksTo(16));
        r.register(id, BUFF_BANNER_ITEM);
    }

    /** Vanilla's BlockEntityType builder is not public on every loader, so each loader builds the type. */
    public interface BlockEntityTypeFactory {
        <T extends BlockEntity> BlockEntityType<T> create(BiFunction<BlockPos, BlockState, T> factory, Block... blocks);
    }

    public static void registerBlockEntities(Registrar<BlockEntityType<?>> r, BlockEntityTypeFactory factory) {
        BUFF_BANNER_BLOCK_ENTITY = factory.create(BuffBannerBlockEntity::new, BUFF_BANNER, WALL_BUFF_BANNER);
        r.register(BuffBanners.id("buff_banner"), BUFF_BANNER_BLOCK_ENTITY);
    }

    public static void registerRecipeSerializers(Registrar<RecipeSerializer<?>> r) {
        BANNER_COMBINE = new CustomRecipe.Serializer<>(BannerCombineRecipe::new);
        r.register(BuffBanners.id("banner_combine"), BANNER_COMBINE);
    }

    public static void registerCreativeTabs(Registrar<CreativeModeTab> r, Supplier<CreativeModeTab.Builder> builder) {
        CreativeModeTab tab = builder.get()
                .title(Component.translatable("itemGroup.buffbanners"))
                .icon(() -> BuffBannerItem.create(EntityType.ZOMBIE, 1))
                .displayItems((params, output) -> {
                    BuiltInRegistries.ENTITY_TYPE.stream()
                            .filter(type -> BuffBannersConfig.get().killsRequired(type) > 0)
                            .sorted(Comparator.comparing(type -> BuiltInRegistries.ENTITY_TYPE.getKey(type).toString()))
                            .forEach(type -> output.accept(BuffBannerItem.create(type, 1)));
                    BannerGroups.all().forEach(group -> output.accept(BuffBannerItem.create(BannerData.ofGroup(group, 1))));
                })
                .build();
        r.register(BuffBanners.id("buff_banners"), tab);
    }

    private static BlockBehaviour.Properties bannerProperties(ResourceLocation id) {
        return BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, id))
                .mapColor(MapColor.WOOD)
                .forceSolidOn()
                .instrument(NoteBlockInstrument.BASS)
                .noCollission()
                .strength(1.0F)
                .sound(SoundType.WOOD)
                .ignitedByLava()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }
}

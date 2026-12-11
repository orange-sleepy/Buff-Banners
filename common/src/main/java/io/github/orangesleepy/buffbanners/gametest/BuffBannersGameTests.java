package io.github.orangesleepy.buffbanners.gametest;

import io.github.orangesleepy.buffbanners.block.AbstractBuffBannerBlock;
import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import io.github.orangesleepy.buffbanners.recipe.BannerCombineRecipe;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * In-game test logic, run only by the game test server (./gradlew :fabric:runGametest or :neoforge:runGameTestServer).
 * Each loader declares the tests in its own class, which calls these methods. Never loaded during normal play.
 */
@SuppressWarnings("removal")
public final class BuffBannersGameTests {
    /** Kills, delays and the structure size are small, so every test fits in this many ticks. */
    public static final int TIMEOUT = 100;

    private BuffBannersGameTests() {
    }

    public static void combineSameMobAddsLevels(GameTestHelper helper) {
        BannerCombineRecipe recipe = new BannerCombineRecipe(CraftingBookCategory.MISC);
        ItemStack result = recipe.assemble(input(BuffBannerItem.create(EntityType.ZOMBIE, 1),
                BuffBannerItem.create(EntityType.ZOMBIE, 2)), helper.getLevel().registryAccess());
        BannerData data = result.get(ModContent.BANNER_DATA);
        helper.assertTrue(data != null && data.level() == 3, "I + II should give III, got " + data);
        helper.assertTrue(data.radius() == 32, "Level III radius should be 32, got " + data.radius());

        helper.assertFalse(recipe.matches(input(BuffBannerItem.create(EntityType.ZOMBIE, 1),
                BuffBannerItem.create(EntityType.SKELETON, 1)), helper.getLevel()), "Different mobs must not combine");
        helper.assertFalse(recipe.matches(input(BuffBannerItem.create(EntityType.ZOMBIE, 4),
                BuffBannerItem.create(EntityType.ZOMBIE, 2)), helper.getLevel()), "Combining past the max level must fail");
        helper.assertFalse(recipe.matches(input(BuffBannerItem.create(EntityType.ZOMBIE, 1)), helper.getLevel()),
                "One banner alone is not a recipe");
        helper.succeed();
    }

    public static void bannerBuffsDamageAgainstItsMob(GameTestHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayerInLevel();
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5)));
        placeBanner(helper, new BlockPos(4, 1, 4), EntityType.ZOMBIE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        Skeleton skeleton = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(6, 1, 6));

        helper.runAfterDelay(25, () -> {
            helper.assertTrue(BuffTracker.has(player, EntityType.ZOMBIE), "Player in the zone should have the zombie buff");
            helper.assertFalse(BuffTracker.has(player, EntityType.SKELETON), "Zombie banner must not buff against skeletons");
            helper.assertTrue(player.hasEffect(ModContent.bannerBuffHolder()), "Player should see the banner effect");

            float bonus = (float) BuffBannersConfig.get().damageBonus;
            assertNear(helper, damageDealt(zombie, player), 10.0F * (1 + bonus), "zombie damage");
            assertNear(helper, damageDealt(skeleton, player), 10.0F, "skeleton damage");

            float reduction = (float) BuffBannersConfig.get().damageReduction;
            float taken = BuffTracker.modifyDamage(player, player.damageSources().mobAttack(zombie), 10.0F);
            assertNear(helper, taken, 10.0F * (1 - reduction), "damage taken from zombie");
            helper.succeed();
        });
    }

    public static void killingEnoughMobsDropsABanner(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayerInLevel();
        int required = BuffBannersConfig.get().killsRequired(EntityType.HUSK);
        helper.assertTrue(required > 0, "Husks should give banners");
        BlockPos spot = new BlockPos(3, 1, 3);
        for (int i = 0; i < required; i++) {
            helper.assertFalse(bannerDropped(helper, spot), "Banner dropped too early, after " + i + " kills");
            var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, spot);
            husk.hurt(player.damageSources().playerAttack(player), 1000.0F);
        }
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(bannerDropped(helper, spot), "A husk banner should drop after " + required + " kills");
            helper.succeed();
        });
    }

    /** Hits the mob for 10 and returns the health it lost (mobs may burn in daylight, so measure around the hit). */
    private static float damageDealt(net.minecraft.world.entity.LivingEntity mob, Player player) {
        mob.clearFire();
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0.0);
        mob.invulnerableTime = 0;
        mob.setHealth(mob.getMaxHealth());
        mob.hurt(player.damageSources().playerAttack(player), 10.0F);
        return mob.getMaxHealth() - mob.getHealth();
    }

    private static boolean bannerDropped(GameTestHelper helper, BlockPos spot) {
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(spot)).inflate(3));
        return items.stream().anyMatch(item -> {
            BannerData data = item.getItem().get(ModContent.BANNER_DATA);
            return data != null && data.entityType().orElse(null) == EntityType.HUSK;
        });
    }

    private static void placeBanner(GameTestHelper helper, BlockPos pos, EntityType<?> type) {
        BlockState state = ModContent.BUFF_BANNER.defaultBlockState().setValue(AbstractBuffBannerBlock.FACING, Direction.NORTH);
        helper.setBlock(pos, state);
        var blockEntity = helper.getBlockEntity(pos);
        helper.assertTrue(blockEntity != null, "Banner block entity missing");
        blockEntity.applyComponentsFromItemStack(BuffBannerItem.create(type, 1));
    }

    private static CraftingInput input(ItemStack... stacks) {
        return CraftingInput.of(3, 3, padded(stacks));
    }

    private static List<ItemStack> padded(ItemStack... stacks) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            grid[i] = i < stacks.length ? stacks[i] : ItemStack.EMPTY;
        }
        return List.of(grid);
    }

    private static void assertNear(GameTestHelper helper, float actual, float expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 0.01F, what + ": expected " + expected + ", got " + actual);
    }
}

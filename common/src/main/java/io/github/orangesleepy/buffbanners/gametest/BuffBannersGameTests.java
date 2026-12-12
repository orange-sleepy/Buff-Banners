package io.github.orangesleepy.buffbanners.gametest;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.block.AbstractBuffBannerBlock;
import io.github.orangesleepy.buffbanners.buff.KillTracker;
import io.github.orangesleepy.buffbanners.client.ZoneOutline;
import io.github.orangesleepy.buffbanners.buff.BuffTracker;
import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BannerData;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import io.github.orangesleepy.buffbanners.recipe.BannerCombineRecipe;
import io.github.orangesleepy.buffbanners.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.List;

/**
 * In-game test logic, run only by the game test server (./gradlew :fabric:runGametest or :neoforge:runGameTestServer).
 * Each loader declares the tests in its own class, which calls these methods. Never loaded during normal play.
 */
@SuppressWarnings("removal")
public final class BuffBannersGameTests {
    /** Kills, delays and the structure size are small, so every test fits in this many ticks. */
    public static final int TIMEOUT = 200;

    /**
     * Position standing on the test structure's floor. Where the floor ends up relative to the
     * test origin changed between Minecraft versions, so look for it.
     */
    private static BlockPos ground(GameTestHelper helper, int x, int z) {
        for (int y = 0; y < 4; y++) {
            if (helper.getBlockState(new BlockPos(x, y, z)).isAir()) {
                return new BlockPos(x, y, z);
            }
        }
        return new BlockPos(x, 2, z);
    }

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
        player.setPos(helper.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(ground(helper, 2, 2))));
        placeBanner(helper, ground(helper, 4, 4), EntityType.ZOMBIE);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, ground(helper, 5, 5));
        Skeleton skeleton = helper.spawnWithNoFreeWill(EntityType.SKELETON, ground(helper, 6, 6));

        helper.runAfterDelay(25, () -> {
            helper.assertTrue(BuffTracker.has(player, EntityType.ZOMBIE), "Player in the zone should have the zombie buff");
            helper.assertFalse(BuffTracker.has(player, EntityType.SKELETON), "Zombie banner must not buff against skeletons");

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
        BlockPos spot = ground(helper, 3, 3);

        // 1st banner after `required` kills, 2nd after `2 * required` more, 3rd after `3 * required` more.
        int kills = 0;
        for (int banner = 1; banner <= 3; banner++) {
            int goal = BuffBannersConfig.get().increasingKillGoal ? required * banner : required;
            for (int i = 0; i < goal; i++) {
                helper.assertTrue(bannersDropped(helper, spot) == banner - 1,
                        "Expected " + (banner - 1) + " banners after " + kills + " kills, found " + bannersDropped(helper, spot));
                var husk = helper.spawnWithNoFreeWill(EntityType.HUSK, spot);
                husk.hurt(player.damageSources().playerAttack(player), 1000.0F);
                kills++;
            }
        }
        int totalKills = kills;
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(bannersDropped(helper, spot) == 3, "Expected 3 banners after " + totalKills + " kills");
            helper.succeed();
        });
    }

    public static void bannerCountFormulaMatchesLoop(GameTestHelper helper) {
        BuffBannersConfig config = BuffBannersConfig.get();
        boolean original = config.increasingKillGoal;
        try {
            for (boolean increasing : new boolean[]{true, false}) {
                config.increasingKillGoal = increasing;
                for (int required : new int[]{1, 3, 10, 25, 50}) {
                    int expected = 0;
                    for (long total = 1; total <= 20_000; total++) {
                        while (config.killsForBanner(required, expected + 1) < total) {
                            expected++;
                        }
                        int actual = config.bannersEarnedBefore(required, total);
                        if (actual != expected) {
                            helper.fail("required=" + required + " increasing=" + increasing + " total=" + total
                                    + ": expected " + expected + ", got " + actual);
                        }
                    }
                }
            }
        } finally {
            config.increasingKillGoal = original;
        }
        helper.succeed();
    }

    public static void groupBannersCraftAndCombine(GameTestHelper helper) {
        ResourceLocation undead = BuffBanners.id("undead");
        BannerData group = BannerCombineRecipe.combine(input(BuffBannerItem.create(EntityType.ZOMBIE, 2),
                BuffBannerItem.create(EntityType.SKELETON, 3), BuffBannerItem.create(EntityType.HUSK, 2),
                BuffBannerItem.create(EntityType.STRAY, 4)));
        helper.assertTrue(group != null && group.group() && group.target().equals(undead) && group.level() == 2,
                "4 different undead banners should make an undead banner at the lowest level (II), got " + group);

        helper.assertTrue(BannerCombineRecipe.combine(input(BuffBannerItem.create(EntityType.ZOMBIE, 1),
                BuffBannerItem.create(EntityType.SKELETON, 1), BuffBannerItem.create(EntityType.HUSK, 1))) == null,
                "3 undead banners are not enough");
        helper.assertTrue(BannerCombineRecipe.combine(input(BuffBannerItem.create(EntityType.ZOMBIE, 1),
                BuffBannerItem.create(EntityType.SKELETON, 1), BuffBannerItem.create(EntityType.HUSK, 1),
                BuffBannerItem.create(EntityType.SPIDER, 1))) == null, "A spider is not undead");
        helper.assertTrue(BannerCombineRecipe.combine(input(BuffBannerItem.create(EntityType.ZOMBIE, 1),
                BuffBannerItem.create(EntityType.ZOMBIE, 1), BuffBannerItem.create(EntityType.SKELETON, 1),
                BuffBannerItem.create(EntityType.HUSK, 1))) == null, "The 4 mobs must be different");

        BannerData merged = BannerCombineRecipe.combine(input(BuffBannerItem.create(BannerData.ofGroup(undead, 1)),
                BuffBannerItem.create(BannerData.ofGroup(undead, 2))));
        helper.assertTrue(merged != null && merged.group() && merged.level() == 3, "Undead I + II should give III, got " + merged);
        helper.succeed();
    }

    public static void groupBannerBuffsEveryMember(GameTestHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayerInLevel();
        player.setPos(helper.absoluteVec(net.minecraft.world.phys.Vec3.atBottomCenterOf(ground(helper, 2, 2))));
        placeBanner(helper, ground(helper, 4, 4), BannerData.ofGroup(BuffBanners.id("undead"), 1));
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(BuffTracker.has(player, EntityType.ZOMBIE), "Undead banner should buff against zombies");
            helper.assertTrue(BuffTracker.has(player, EntityType.PHANTOM), "Undead banner should buff against phantoms");
            helper.assertFalse(BuffTracker.has(player, EntityType.SPIDER), "Undead banner must not buff against spiders");
            helper.succeed();
        });
    }

    public static void killsCommandListsKills(GameTestHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayerInLevel();
        for (int i = 0; i < 3; i++) {
            var creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, ground(helper, 3, 3));
            creeper.hurt(player.damageSources().playerAttack(player), 1000.0F);
        }
        int creeperKills = KillTracker.get(helper.getLevel().getServer()).getAllKills(player.getUUID())
                .getOrDefault("minecraft:creeper", 0);
        helper.assertTrue(creeperKills == 3, "Expected 3 creeper kills, got " + creeperKills);
        try {
            int lines = helper.getLevel().getServer().getCommands().getDispatcher()
                    .execute("buffbanners kills", player.createCommandSourceStack());
            helper.assertTrue(lines >= 1, "Command should list at least one mob, listed " + lines);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            helper.fail("Command failed: " + e.getMessage());
        }
        helper.succeed();
    }

    public static void mergedZoneOutlineHasNoInnerLines(GameTestHelper helper) {
        AABB a = new AABB(0, 0, 0, 10, 10, 10);
        helper.assertTrue(ZoneOutline.of(List.of(a), 4).edges.size() == 12, "One zone should have 12 edges");

        // Same height, overlapping in x: the union is one box.
        AABB b = new AABB(5, 0, 0, 15, 10, 10);
        int merged = ZoneOutline.of(List.of(a, b), 4).edges.size();
        helper.assertTrue(merged == 12, "Two zones forming one box should have 12 edges, got " + merged);

        // Shifted up: an L shape. No line may run through the inside of the shape.
        AABB c = new AABB(5, 5, 0, 15, 15, 10);
        ZoneOutline outline = ZoneOutline.of(List.of(a, c), 4);
        helper.assertTrue(outline.edges.size() > 12, "L shape should have more than 12 edges");
        for (List<float[]> segments : List.of(outline.edges, outline.grid)) {
            for (float[] seg : segments) {
                double mx = (seg[0] + seg[3]) / 2.0, my = (seg[1] + seg[4]) / 2.0, mz = (seg[2] + seg[5]) / 2.0;
                for (AABB box : List.of(a, c)) {
                    if (box.deflate(0.01).contains(mx, my, mz)) {
                        helper.fail("Line inside the merged zone at " + mx + ", " + my + ", " + mz);
                    }
                }
            }
        }

        // 40 overlapping zones (a big banner field) must stay quick: this runs when a banner changes.
        java.util.Random random = new java.util.Random(1);
        List<AABB> field = new java.util.ArrayList<>();
        for (int i = 0; i < 40; i++) {
            int x = random.nextInt(120), y = random.nextInt(20), z = random.nextInt(120), r = 16 + 8 * random.nextInt(5);
            field.add(new AABB(x - r, y - r, z - r, x + r + 1, y + r + 1, z + r + 1));
        }
        long start = System.nanoTime();
        ZoneOutline big = ZoneOutline.of(field, 4);
        long millis = (System.nanoTime() - start) / 1_000_000;
        io.github.orangesleepy.buffbanners.BuffBanners.LOGGER.info("Outline of 40 zones: {} ms, {} edges, {} grid lines",
                millis, big.edges.size(), big.grid.size());
        helper.assertTrue(millis < 250, "Outline of 40 zones took " + millis + " ms");
        helper.succeed();
    }

    public static void breakingEitherHalfDropsTheBanner(GameTestHelper helper) {
        BlockPos bottom = ground(helper, 2, 2);
        BlockPos top = ground(helper, 5, 5);
        placeBanner(helper, bottom, EntityType.SPIDER);
        placeBanner(helper, top, EntityType.SPIDER);

        // Break the bottom half of one banner and the top half of the other.
        helper.getLevel().destroyBlock(helper.absolutePos(bottom), true);
        helper.getLevel().destroyBlock(helper.absolutePos(top.above()), true);

        helper.runAfterDelay(2, () -> {
            helper.assertBlockNotPresent(ModContent.BUFF_BANNER, bottom.above());
            helper.assertBlockNotPresent(ModContent.BUFF_BANNER, top);
            List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(10));
            int banners = 0;
            for (ItemEntity item : items) {
                BannerData data = item.getItem().get(ModContent.BANNER_DATA);
                helper.assertTrue(data != null && data.entityType().orElse(null) == EntityType.SPIDER,
                        "Dropped banner lost its mob: " + item.getItem());
                banners += item.getItem().getCount();
            }
            helper.assertTrue(banners == 2, "Expected 2 banners dropped, got " + banners);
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

    private static int bannersDropped(GameTestHelper helper, BlockPos spot) {
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(spot)).inflate(3));
        return items.stream().filter(item -> {
            BannerData data = item.getItem().get(ModContent.BANNER_DATA);
            return data != null && data.entityType().orElse(null) == EntityType.HUSK;
        }).mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static void placeBanner(GameTestHelper helper, BlockPos pos, EntityType<?> type) {
        placeBanner(helper, pos, BannerData.of(type, 1));
    }

    private static void placeBanner(GameTestHelper helper, BlockPos pos, BannerData data) {
        BlockState state = ModContent.BUFF_BANNER.defaultBlockState().setValue(AbstractBuffBannerBlock.FACING, Direction.NORTH);
        // Set both halves directly, like a player placing it (helper.setBlock would drop a lone half).
        helper.getLevel().setBlock(helper.absolutePos(pos), state, 3);
        helper.getLevel().setBlock(helper.absolutePos(pos.above()), state.setValue(AbstractBuffBannerBlock.HALF, DoubleBlockHalf.UPPER), 3);
        var blockEntity = helper.getBlockEntity(pos);
        helper.assertTrue(blockEntity != null, "Banner block entity missing");
        blockEntity.applyComponentsFromItemStack(BuffBannerItem.create(data));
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

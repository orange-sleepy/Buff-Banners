package io.github.orangesleepy.buffbanners.fabric;

import io.github.orangesleepy.buffbanners.gametest.BuffBannersGameTests;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class BuffBannersFabricGameTests implements FabricGameTest {
    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void combineSameMobAddsLevels(GameTestHelper helper) {
        BuffBannersGameTests.combineSameMobAddsLevels(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void bannerBuffsDamageAgainstItsMob(GameTestHelper helper) {
        BuffBannersGameTests.bannerBuffsDamageAgainstItsMob(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void killingEnoughMobsDropsABanner(GameTestHelper helper) {
        BuffBannersGameTests.killingEnoughMobsDropsABanner(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void breakingEitherHalfDropsTheBanner(GameTestHelper helper) {
        BuffBannersGameTests.breakingEitherHalfDropsTheBanner(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void bannerCountFormulaMatchesLoop(GameTestHelper helper) {
        BuffBannersGameTests.bannerCountFormulaMatchesLoop(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void groupBannersCraftAndCombine(GameTestHelper helper) {
        BuffBannersGameTests.groupBannersCraftAndCombine(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void groupBannerBuffsEveryMember(GameTestHelper helper) {
        BuffBannersGameTests.groupBannerBuffsEveryMember(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void killsCommandListsKills(GameTestHelper helper) {
        BuffBannersGameTests.killsCommandListsKills(helper);
    }

    @GameTest(template = "buffbanners:empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void mergedZoneOutlineHasNoInnerLines(GameTestHelper helper) {
        BuffBannersGameTests.mergedZoneOutlineHasNoInnerLines(helper);
    }
}

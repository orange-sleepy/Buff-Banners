package io.github.orangesleepy.buffbanners.neoforge;

import io.github.orangesleepy.buffbanners.BuffBanners;
import io.github.orangesleepy.buffbanners.gametest.BuffBannersGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(BuffBanners.MOD_ID)
@PrefixGameTestTemplate(false)
public class BuffBannersNeoForgeGameTests {
    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void combineSameMobAddsLevels(GameTestHelper helper) {
        BuffBannersGameTests.combineSameMobAddsLevels(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void bannerBuffsDamageAgainstItsMob(GameTestHelper helper) {
        BuffBannersGameTests.bannerBuffsDamageAgainstItsMob(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void killingEnoughMobsDropsABanner(GameTestHelper helper) {
        BuffBannersGameTests.killingEnoughMobsDropsABanner(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void breakingEitherHalfDropsTheBanner(GameTestHelper helper) {
        BuffBannersGameTests.breakingEitherHalfDropsTheBanner(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void bannerCountFormulaMatchesLoop(GameTestHelper helper) {
        BuffBannersGameTests.bannerCountFormulaMatchesLoop(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void groupBannersCraftAndCombine(GameTestHelper helper) {
        BuffBannersGameTests.groupBannersCraftAndCombine(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void groupBannerBuffsEveryMember(GameTestHelper helper) {
        BuffBannersGameTests.groupBannerBuffsEveryMember(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void killsCommandListsKills(GameTestHelper helper) {
        BuffBannersGameTests.killsCommandListsKills(helper);
    }

    @GameTest(template = "empty", timeoutTicks = BuffBannersGameTests.TIMEOUT)
    public void mergedZoneOutlineHasNoInnerLines(GameTestHelper helper) {
        BuffBannersGameTests.mergedZoneOutlineHasNoInnerLines(helper);
    }
}

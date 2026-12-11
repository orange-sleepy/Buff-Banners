package io.github.orangesleepy.buffbanners;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class BuffBanners {
    public static final String MOD_ID = "buffbanners";
    public static final Logger LOGGER = LoggerFactory.getLogger("Buff Banners");

    private BuffBanners() {
    }

    /** Called once by each loader, before registration. */
    public static void init(Path configDir) {
        BuffBannersConfig.load(configDir.resolve(MOD_ID + ".json"));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}

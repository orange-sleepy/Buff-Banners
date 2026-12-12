package io.github.orangesleepy.buffbanners.buff;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import io.github.orangesleepy.buffbanners.item.BuffBannerItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Counts each player's kills per mob and drops a banner when a goal is reached. Saved with the world. */
public final class KillTracker extends SavedData {
    private static final String NAME = "buffbanners_kills";
    private static final SavedData.Factory<KillTracker> FACTORY =
            new SavedData.Factory<>(KillTracker::new, KillTracker::load, null);

    private final Map<UUID, Map<String, Integer>> kills = new HashMap<>();

    public static KillTracker get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /**
     * Called by each loader once a living entity has really died (after other mods had a chance
     * to cancel the death).
     *
     * @param killerIsFakePlayer whether the killer is a mod machine acting as a player
     */
    public static void onDeath(LivingEntity victim, DamageSource source, boolean killerIsFakePlayer) {
        if (victim.level().isClientSide || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (killerIsFakePlayer && !BuffBannersConfig.get().fakePlayerKillsCount) {
            return;
        }
        onKill(player, victim);
    }

    public static void onKill(ServerPlayer player, LivingEntity victim) {
        EntityType<?> type = victim.getType();
        BuffBannersConfig config = BuffBannersConfig.get();
        int required = config.killsRequired(type);
        if (required <= 0) {
            return;
        }
        int total = get(player.server).increment(player.getUUID(), BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());

        // Banners already earned before this kill, and the kill counts where the last and next ones drop.
        int earned = config.bannersEarnedBefore(required, total);
        long next = config.killsForBanner(required, earned + 1);

        if (total == next) {
            ItemEntity drop = victim.spawnAtLocation(player.serverLevel(), BuffBannerItem.create(type, 1));
            if (drop != null) {
                drop.setGlowingTag(true);
                drop.setUnlimitedLifetime();
            }
            player.displayClientMessage(Component.translatable("message.buffbanners.earned", type.getDescription())
                    .withStyle(ChatFormatting.GOLD), true);
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        } else if (config.showKillProgress) {
            long previous = config.killsForBanner(required, earned);
            player.displayClientMessage(Component.translatable("message.buffbanners.progress",
                    type.getDescription(), total - previous, next - previous), true);
        }
    }

    /** Kill counts of one player, by entity id. */
    public Map<String, Integer> getAllKills(UUID player) {
        return Map.copyOf(kills.getOrDefault(player, Map.of()));
    }

    public int getKills(UUID player, String entityId) {
        return kills.getOrDefault(player, Map.of()).getOrDefault(entityId, 0);
    }

    private int increment(UUID player, String entityId) {
        int value = kills.computeIfAbsent(player, id -> new HashMap<>()).merge(entityId, 1, Integer::sum);
        setDirty();
        return value;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag players = new CompoundTag();
        kills.forEach((uuid, counts) -> {
            CompoundTag entry = new CompoundTag();
            counts.forEach(entry::putInt);
            players.put(uuid.toString(), entry);
        });
        tag.put("players", players);
        return tag;
    }

    private static KillTracker load(CompoundTag tag, HolderLookup.Provider registries) {
        KillTracker tracker = new KillTracker();
        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            UUID uuid;
            try {
                uuid = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            CompoundTag entry = players.getCompound(key);
            Map<String, Integer> counts = new HashMap<>();
            for (String entityId : entry.getAllKeys()) {
                if (entry.contains(entityId, Tag.TAG_INT)) {
                    counts.put(entityId, entry.getInt(entityId));
                }
            }
            tracker.kills.put(uuid, counts);
        }
        return tracker;
    }
}

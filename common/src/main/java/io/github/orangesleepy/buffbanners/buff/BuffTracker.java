package io.github.orangesleepy.buffbanners.buff;

import io.github.orangesleepy.buffbanners.config.BuffBannersConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers, on the server, which banner zones each player stands in.
 * Banners refresh this every second; an entry expires shortly after the player leaves.
 */
public final class BuffTracker {
    /** Banners refresh every 10 ticks; a buff lasts a bit longer so it never flickers. */
    private static final int BUFF_TICKS = 25;
    private static final Map<UUID, Map<EntityType<?>, Integer>> ACTIVE = new ConcurrentHashMap<>();

    private BuffTracker() {
    }

    public static void grant(ServerPlayer player, EntityType<?> type) {
        int now = player.server.getTickCount();
        Map<EntityType<?>, Integer> buffs = ACTIVE.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        buffs.values().removeIf(expiry -> expiry < now);
        buffs.put(type, now + BUFF_TICKS);
    }

    public static boolean has(Player player, EntityType<?> type) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        Map<EntityType<?>, Integer> buffs = ACTIVE.get(player.getUUID());
        if (buffs == null) {
            return false;
        }
        Integer expiry = buffs.get(type);
        return expiry != null && expiry >= serverPlayer.server.getTickCount();
    }

    public static void forget(UUID player) {
        ACTIVE.remove(player);
    }

    /**
     * Must be called when a server stops. Expiry times count server ticks, which restart at 0
     * on the next server: an old entry would otherwise keep a buff alive for as long as the
     * previous session lasted.
     */
    public static void clear() {
        ACTIVE.clear();
    }

    /** Applies the banner bonus or reduction to damage about to hit {@code target}. */
    public static float modifyDamage(LivingEntity target, DamageSource source, float amount) {
        if (amount <= 0 || target.level().isClientSide) {
            return amount;
        }
        Entity attacker = source.getEntity();
        if (attacker == null) {
            return amount;
        }
        BuffBannersConfig config = BuffBannersConfig.get();
        if (attacker instanceof Player player && !(target instanceof Player)) {
            if (has(player, target.getType())) {
                return (float) (amount * (1.0 + config.damageBonus));
            }
        } else if (target instanceof Player player && !(attacker instanceof Player)) {
            if (has(player, attacker.getType())) {
                return (float) (amount * Math.max(0.0, 1.0 - config.damageReduction));
            }
        }
        return amount;
    }
}

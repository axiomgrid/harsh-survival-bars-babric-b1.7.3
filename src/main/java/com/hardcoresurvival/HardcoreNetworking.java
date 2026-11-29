package com.hardcoresurvival;

import net.minecraft.entity.player.PlayerEntity;
import net.modificationstation.stationapi.api.event.registry.MessageListenerRegistryEvent;
import net.modificationstation.stationapi.api.network.packet.MessagePacket;
import net.modificationstation.stationapi.api.network.packet.PacketHelper;
import net.modificationstation.stationapi.api.registry.Registry;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * StationAPI MessagePacket networking hub for authoritative Multiplayer sync & C2S actions.
 * Avoids long[] arrays for full compatibility with StationAPI 2.0.0-alpha.3 through alpha.6.5+.
 */
public final class HardcoreNetworking {

    public static final Identifier SYNC_STATS = HardcoreSurvivalMod.NAMESPACE.id("sync_stats");
    public static final Identifier REQ_GROUND_SLEEP = HardcoreSurvivalMod.NAMESPACE.id("req_ground_sleep");
    public static final Identifier REQ_DRINK_SOURCE = HardcoreSurvivalMod.NAMESPACE.id("req_drink_source");

    private HardcoreNetworking() {}

    public static void registerListeners(MessageListenerRegistryEvent event) {
        Registry.register(event.registry, SYNC_STATS, HardcoreNetworking::handleSyncStatsS2C);
        Registry.register(event.registry, REQ_GROUND_SLEEP, HardcoreNetworking::handleGroundSleepC2S);
        Registry.register(event.registry, REQ_DRINK_SOURCE, HardcoreNetworking::handleDrinkSourceC2S);
    }

    /**
     * Server -> Client: pushes authoritative HSB survival bars, Sleep Debt, permadeath/ghost status,
     * and memorial counters.
     */
    public static void sendSyncToClient(PlayerEntity player) {
        if (player == null || player.world == null || player.world.isRemote) {
            return;
        }
        if (!(player instanceof SurvivalStatsAccess stats)) {
            return;
        }
        if (!(player instanceof ServerPlayerHooks)) {
            return;
        }

        long days = stats.hsb$getDaysSurvived();
        int daysLow = (int) (days & 0xFFFFFFFFL);
        int daysHigh = (int) (days >>> 32);

        MessagePacket pkt = new MessagePacket(SYNC_STATS);
        pkt.floats = new float[] {
                stats.hsb$getNutrition(),
                stats.hsb$getHydration(),
                stats.hsb$getTemperature(),
                (float) stats.hsb$getAmbientTemperature(),
                stats.hsb$getRest()
        };
        pkt.booleans = new boolean[] {
                stats.hsb$isPermadead(),
                stats.hsb$isGhostMode()
        };
        pkt.ints = new int[] {
                stats.hsb$getCleanWaterDrunk(),
                stats.hsb$getDirtyWaterDrunk(),
                stats.hsb$getMealsEaten(),
                stats.hsb$getRainCollected(),
                stats.hsb$getExhaustionCollapses(),
                stats.hsb$getNightmaresEndured(),
                stats.hsb$getPoisonDamageTaken(),
                stats.hsb$getMobsSlain(),
                daysLow,
                daysHigh
        };
        pkt.strings = new String[] {
                stats.hsb$getDeathCause() != null ? stats.hsb$getDeathCause() : "Slain in hardcore mode"
        };
        PacketHelper.sendTo(player, pkt);
    }

    public static void sendGroundSleepRequest() {
        PacketHelper.send(new MessagePacket(REQ_GROUND_SLEEP));
    }

    public static void sendDrinkSourceRequest() {
        PacketHelper.send(new MessagePacket(REQ_DRINK_SOURCE));
    }

    private static void handleSyncStatsS2C(PlayerEntity player, MessagePacket pkt) {
        if (player == null || player.world == null || !player.world.isRemote) {
            return;
        }
        if (!(player instanceof SurvivalStatsAccess stats)) {
            return;
        }
        if (pkt.floats == null || pkt.floats.length < 5
                || pkt.booleans == null || pkt.booleans.length < 2
                || pkt.ints == null || pkt.ints.length < 10
                || pkt.strings == null || pkt.strings.length < 1) {
            return;
        }
        long days = (((long) pkt.ints[9]) << 32) | (pkt.ints[8] & 0xFFFFFFFFL);
        stats.hsb$applyServerSync(
                pkt.floats[0], pkt.floats[1], pkt.floats[2], pkt.floats[3], pkt.floats[4],
                pkt.booleans[0], pkt.booleans[1],
                pkt.ints[0], pkt.ints[1], pkt.ints[2], pkt.ints[3],
                pkt.ints[4], pkt.ints[5], pkt.ints[6], pkt.ints[7],
                days,
                pkt.strings[0]
        );
    }

    private static void handleGroundSleepC2S(PlayerEntity player, MessagePacket pkt) {
        if (player == null || player.world == null || player.world.isRemote) {
            return;
        }
        if (player instanceof SurvivalStatsAccess stats) {
            stats.hsb$trySleepOnGround();
            sendSyncToClient(player);
        }
    }

    private static void handleDrinkSourceC2S(PlayerEntity player, MessagePacket pkt) {
        if (player == null || player.world == null || player.world.isRemote) {
            return;
        }
        if (player instanceof SurvivalStatsAccess stats) {
            if (stats.hsb$tryDrinkWaterSourceBlock()) {
                if (player instanceof ServerPlayerHooks sh) {
                    sh.hsb$syncServerHealthAndInventory();
                }
                sendSyncToClient(player);
            }
        }
    }
}

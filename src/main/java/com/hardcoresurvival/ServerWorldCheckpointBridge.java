package com.hardcoresurvival;

/**
 * Side-safe bridge between common gameplay mixins (WorldMixin, PlayerEntityMixin) and
 * the dedicated server world checkpoint / rollback controller (MinecraftServerMixin).
 * Remains null in Singleplayer / on Clients.
 */
public final class ServerWorldCheckpointBridge {

    public interface Handler {
        void requestSharedBedCheckpoint(long worldTime, int bedSleeperCount);
        void triggerDeathRollback(String playerName, String deathCause);
        void broadcastChat(String message);
    }

    public static Handler handler = null;

    private ServerWorldCheckpointBridge() {}
}

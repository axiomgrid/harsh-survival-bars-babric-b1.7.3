package com.hardcoresurvival.gui;

import com.hardcoresurvival.SurvivalStatsAccess;
import com.hardcoresurvival.WorldSnapshotIO;
import com.hardcoresurvival.WorldStorageAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.SingleplayerInteractionManager;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.storage.RegionIo;
import net.minecraft.world.storage.WorldStorage;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

/**
 * Manages the single per-world Bed Checkpoint inside {@code <world>/hsb_saves/sleep_save/} for Singleplayer,
 * delegating disk snapshot I/O to side-safe {@link WorldSnapshotIO}.
 */
public final class SaveSlotManager {

    public static final String SAVES_DIR_NAME = WorldSnapshotIO.SAVES_DIR_NAME;
    public static final String SLOT_DIR_NAME = WorldSnapshotIO.SLOT_DIR_NAME;
    private static final String TEMP_DIR_NAME = WorldSnapshotIO.TEMP_DIR_NAME;
    private static final String META_FILE_NAME = WorldSnapshotIO.META_FILE_NAME;
    public static final int MAX_TAG_LENGTH = 40;

    private SaveSlotManager() {}

    public static final class SaveSlot {
        public final File dir;
        public final String label;
        public final String tag;
        public final String createdAt;
        public final long timestamp;
        public final long day;
        public final int hp;
        public final int temp;
        public final int nut;
        public final int hyd;
        public final int rest;
        public final int x;
        public final int y;
        public final int z;

        public SaveSlot(File dir, String label, String tag, String createdAt, long timestamp,
                        long day, int hp, int temp, int nut, int hyd, int rest,
                        int x, int y, int z) {
            this.dir = dir;
            this.label = label;
            this.tag = tag == null ? "" : tag;
            this.createdAt = createdAt;
            this.timestamp = timestamp;
            this.day = day;
            this.hp = hp;
            this.temp = temp;
            this.nut = nut;
            this.hyd = hyd;
            this.rest = rest;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static File resolveWorldDir(World world) {
        if (!(world instanceof WorldStorageAccess access)) {
            return null;
        }
        WorldStorage ws = access.hsb$getStorage();
        if (ws == null) {
            return null;
        }
        File marker = ws.getWorldPropertiesFile("hardcore_memorial");
        if (marker == null) {
            return null;
        }
        File dataDir = marker.getParentFile();
        File worldDir = (dataDir != null && dataDir.getParentFile() != null) ? dataDir.getParentFile() : dataDir;
        return (worldDir != null && worldDir.isDirectory()) ? worldDir : null;
    }

    /**
     * Returns the single sleep checkpoint save slot for this world, or null if none exists yet.
     * Falls back to the newest legacy {@code save_*} directory if present from an earlier mod version.
     */
    public static SaveSlot getSleepSave(File worldDir) {
        if (worldDir == null) {
            return null;
        }
        File savesRoot = new File(worldDir, SAVES_DIR_NAME);
        if (!savesRoot.isDirectory()) {
            return null;
        }

        File primary = new File(savesRoot, SLOT_DIR_NAME);
        if (primary.isDirectory() && new File(primary, "level.dat").isFile()) {
            return readSlot(primary);
        }

        // Backward-compatibility fallback for any legacy multi-slot save from an earlier version
        File[] children = savesRoot.listFiles();
        if (children == null) {
            return null;
        }
        SaveSlot newest = null;
        for (File child : children) {
            if (!child.isDirectory() || TEMP_DIR_NAME.equals(child.getName())) {
                continue;
            }
            if (!new File(child, "level.dat").isFile()) {
                continue;
            }
            SaveSlot slot = readSlot(child);
            if (newest == null || slot.timestamp > newest.timestamp) {
                newest = slot;
            }
        }
        return newest;
    }

    private static SaveSlot readSlot(File dir) {
        Properties props = new Properties();
        File metaFile = new File(dir, META_FILE_NAME);
        if (metaFile.isFile()) {
            try (InputStream in = new FileInputStream(metaFile)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        String label = props.getProperty("label", "Sleep Checkpoint");
        String tag = sanitizeTag(props.getProperty("tag", ""));
        String createdAt = props.getProperty("createdAt", "");
        long timestamp = parseLong(props.getProperty("timestamp"), dir.lastModified());
        long day = parseLong(props.getProperty("day"), 0L);
        int hp = parseInt(props.getProperty("hp"), 20);
        int temp = parseInt(props.getProperty("temp"), 10);
        int nut = parseInt(props.getProperty("nut"), 20);
        int hyd = parseInt(props.getProperty("hyd"), 20);
        int rest = parseInt(props.getProperty("rest"), 20);
        int x = parseInt(props.getProperty("x"), 0);
        int y = parseInt(props.getProperty("y"), 64);
        int z = parseInt(props.getProperty("z"), 0);
        return new SaveSlot(dir, label, tag, createdAt, timestamp, day, hp, temp, nut, hyd, rest, x, y, z);
    }

    /**
     * Overwrites the single sleep checkpoint save slot cleanly (staging to a temp folder first
     * so an interrupted write never corrupts the previous checkpoint).
     */
    public static String saveSleepCheckpoint(Minecraft mc, String sleepSource) {
        if (mc == null || mc.world == null || mc.isWorldRemote()) {
            return "Saves are only available in singleplayer.";
        }
        if (mc.player instanceof SurvivalStatsAccess stats && (stats.hsb$isPermadead() || stats.hsb$isGhostMode())) {
            return "Cannot update sleep save while dead or in Ghost Mode.";
        }
        File worldDir = resolveWorldDir(mc.world);
        if (worldDir == null) {
            return "Could not locate world save folder.";
        }

        try {
            // Flush all dirty chunks, entities, and player NBT to disk before copying
            mc.world.saveWithLoadingDisplay(true, null);
            RegionIo.flush();

            if (!new File(worldDir, "level.dat").isFile()) {
                return "World level.dat was not flushed to disk yet.";
            }

            long now = System.currentTimeMillis();
            long day = mc.world.getTime() / 24000L;
            String dateStr = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(now));
            String suffix = (sleepSource != null && !sleepSource.isEmpty()) ? (" - " + sleepSource) : "";
            String label = "Day " + day + " (" + new SimpleDateFormat("HH:mm:ss").format(new Date(now)) + ")" + suffix;

            Properties props = new Properties();
            props.setProperty("label", label);
            props.setProperty("tag", "");
            props.setProperty("createdAt", dateStr);
            props.setProperty("timestamp", Long.toString(now));
            props.setProperty("day", Long.toString(day));
            if (mc.player != null) {
                props.setProperty("hp", Integer.toString(mc.player.health));
                props.setProperty("x", Integer.toString(MathHelper.floor(mc.player.x)));
                props.setProperty("y", Integer.toString(MathHelper.floor(mc.player.y)));
                props.setProperty("z", Integer.toString(MathHelper.floor(mc.player.z)));
                if (mc.player instanceof SurvivalStatsAccess stats) {
                    props.setProperty("temp", Integer.toString(Math.round(stats.hsb$getTemperature())));
                    props.setProperty("nut", Integer.toString((int) Math.ceil(stats.hsb$getNutrition())));
                    props.setProperty("hyd", Integer.toString((int) Math.ceil(stats.hsb$getHydration())));
                    props.setProperty("rest", Integer.toString((int) Math.ceil(stats.hsb$getRest())));
                }
            }

            WorldSnapshotIO.writeWorldSnapshot(worldDir, props);
            return null;
        } catch (Throwable t) {
            return "Save failed: " + t.getMessage();
        }
    }

    public static String loadSave(Minecraft mc, File worldDir, SaveSlot slot) {
        if (mc == null || worldDir == null || slot == null || !slot.dir.isDirectory()) {
            return "Invalid save slot.";
        }
        if (mc.isWorldRemote()) {
            return "Cannot reload saves in multiplayer.";
        }
        if (!new File(slot.dir, "level.dat").isFile()) {
            return "Checkpoint save is missing level.dat.";
        }
        String folderName = worldDir.getName();
        String displayName = (mc.world != null && mc.world.getProperties() != null && mc.world.getProperties().getName() != null)
                ? mc.world.getProperties().getName()
                : folderName;

        try {
            // Unload the active world and release all open .mcr RegionFile handles on Windows
            mc.setWorld(null);
            RegionIo.flush();
            System.gc();

            // Restore snapshot files back into the world directory
            WorldSnapshotIO.restoreWorldSnapshot(worldDir, slot.dir);

            // Match vanilla SelectWorldScreen.selectWorld: reset interactionManager, clear GUI, startGame, clear GUI
            mc.setScreen(null);
            mc.interactionManager = new SingleplayerInteractionManager(mc);
            mc.startGame(folderName, displayName, 0L);
            mc.setScreen(null);
            return null;
        } catch (Throwable t) {
            t.printStackTrace();
            return "Load failed: " + t.getMessage();
        }
    }

    public static String updateSaveTag(SaveSlot slot, String newTag) {
        if (slot == null || slot.dir == null || !slot.dir.isDirectory()) {
            return "No sleep save exists yet.";
        }
        File metaFile = new File(slot.dir, META_FILE_NAME);
        Properties props = new Properties();
        if (metaFile.isFile()) {
            try (InputStream in = new FileInputStream(metaFile)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        } else {
            props.setProperty("label", slot.label);
            props.setProperty("createdAt", slot.createdAt);
            props.setProperty("timestamp", Long.toString(slot.timestamp));
            props.setProperty("day", Long.toString(slot.day));
            props.setProperty("hp", Integer.toString(slot.hp));
            props.setProperty("temp", Integer.toString(slot.temp));
            props.setProperty("nut", Integer.toString(slot.nut));
            props.setProperty("hyd", Integer.toString(slot.hyd));
            props.setProperty("rest", Integer.toString(slot.rest));
            props.setProperty("x", Integer.toString(slot.x));
            props.setProperty("y", Integer.toString(slot.y));
            props.setProperty("z", Integer.toString(slot.z));
        }
        props.setProperty("tag", sanitizeTag(newTag));
        try (OutputStream out = new FileOutputStream(metaFile)) {
            props.store(out, "Hardcore Survival Bars Sleep Checkpoint");
            return null;
        } catch (IOException e) {
            return "Failed to save tag: " + e.getMessage();
        }
    }

    public static String sanitizeTag(String raw) {
        if (raw == null) {
            return "";
        }
        String cleaned = raw.replace('\r', ' ').replace('\n', ' ').replace('\u00a7', ' ').trim();
        if (cleaned.length() > MAX_TAG_LENGTH) {
            cleaned = cleaned.substring(0, MAX_TAG_LENGTH).trim();
        }
        return cleaned;
    }

    public static boolean deleteSave(SaveSlot slot) {
        if (slot == null || slot.dir == null || !slot.dir.isDirectory()) {
            return false;
        }
        WorldSnapshotIO.deleteRecursive(slot.dir);
        return !slot.dir.exists();
    }

    private static long parseLong(String s, long fallback) {
        if (s == null) return fallback;
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseInt(String s, int fallback) {
        if (s == null) return fallback;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}

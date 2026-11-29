package com.hardcoresurvival;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Side-safe (pure java.io) world snapshot utility shared by both Singleplayer (SaveSlotManager)
 * and Dedicated Server (MinecraftServerMixin) for the single world checkpoint at
 * {@code <world>/hsb_saves/sleep_save/}.
 */
public final class WorldSnapshotIO {

    public static final String SAVES_DIR_NAME = "hsb_saves";
    public static final String SLOT_DIR_NAME = "sleep_save";
    public static final String TEMP_DIR_NAME = "sleep_save_tmp";
    public static final String META_FILE_NAME = "hsb_meta.properties";

    private WorldSnapshotIO() {}

    public static File getCheckpointDir(File worldDir) {
        if (worldDir == null) return null;
        return new File(new File(worldDir, SAVES_DIR_NAME), SLOT_DIR_NAME);
    }

    public static boolean hasCheckpoint(File worldDir) {
        File cp = getCheckpointDir(worldDir);
        return cp != null && cp.isDirectory() && new File(cp, "level.dat").isFile();
    }

    /**
     * Stages a full world snapshot into {@code sleep_save_tmp}, writes metadata,
     * removes old checkpoint folder(s) so strictly ONE world checkpoint exists,
     * and promotes {@code sleep_save_tmp} -> {@code sleep_save}.
     */
    public static void writeWorldSnapshot(File worldDir, Properties meta) throws IOException {
        File savesRoot = new File(worldDir, SAVES_DIR_NAME);
        if (!savesRoot.exists() && !savesRoot.mkdirs()) {
            throw new IOException("Failed to create " + SAVES_DIR_NAME);
        }

        File tempDir = new File(savesRoot, TEMP_DIR_NAME);
        if (tempDir.exists()) {
            deleteRecursive(tempDir);
        }
        if (!tempDir.mkdirs()) {
            throw new IOException("Failed to create temporary snapshot folder");
        }

        copyWorldContents(worldDir, tempDir, true);

        if (meta != null) {
            try (OutputStream out = new FileOutputStream(new File(tempDir, META_FILE_NAME))) {
                meta.store(out, "HSB Shared World Checkpoint");
            }
        }

        // Remove old slot(s) so strictly ONE world checkpoint exists
        File[] existing = savesRoot.listFiles();
        if (existing != null) {
            for (File f : existing) {
                if (!TEMP_DIR_NAME.equals(f.getName())) {
                    deleteRecursive(f);
                }
            }
        }

        File finalDir = new File(savesRoot, SLOT_DIR_NAME);
        if (!tempDir.renameTo(finalDir)) {
            if (!finalDir.exists() && !finalDir.mkdirs()) {
                throw new IOException("Failed to finalize checkpoint folder");
            }
            copyWorldContents(tempDir, finalDir, true);
            File tmpMeta = new File(tempDir, META_FILE_NAME);
            if (tmpMeta.isFile()) {
                copyFile(tmpMeta, new File(finalDir, META_FILE_NAME));
            }
            deleteRecursive(tempDir);
        }
    }

    /**
     * Clears live world files (preserving {@code hsb_saves}, {@code session.lock}, and
     * {@code hardcore_memorial.txt}) and copies {@code slotDir} back into {@code worldDir}.
     */
    public static void restoreWorldSnapshot(File worldDir, File slotDir) throws IOException {
        if (worldDir == null || slotDir == null || !slotDir.isDirectory()) {
            throw new IOException("Invalid checkpoint directory");
        }
        if (!new File(slotDir, "level.dat").isFile()) {
            throw new IOException("Checkpoint snapshot is missing level.dat");
        }
        File[] existing = worldDir.listFiles();
        if (existing != null) {
            for (File f : existing) {
                String name = f.getName();
                if (SAVES_DIR_NAME.equals(name) || "session.lock".equals(name) || "hardcore_memorial.txt".equals(name)) {
                    continue;
                }
                deleteRecursive(f);
            }
        }
        copyWorldContents(slotDir, worldDir, false);
        if (!new File(worldDir, "level.dat").isFile()) {
            throw new IOException("Failed to restore level.dat into world folder");
        }
    }

    public static void copyWorldContents(File srcDir, File dstDir, boolean savingSnapshot) throws IOException {
        File[] children = srcDir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            String name = child.getName();
            if (SAVES_DIR_NAME.equals(name) || "session.lock".equals(name)) {
                continue;
            }
            if (savingSnapshot && "hardcore_memorial.txt".equals(name)) {
                continue;
            }
            if (!savingSnapshot && META_FILE_NAME.equals(name)) {
                continue;
            }
            File target = new File(dstDir, name);
            if (child.isDirectory()) {
                if (!target.exists() && !target.mkdirs()) {
                    throw new IOException("Could not create directory: " + target);
                }
                copyWorldContents(child, target, savingSnapshot);
            } else if (child.isFile()) {
                copyFile(child, target);
            }
        }
    }

    public static void copyFile(File src, File dst) throws IOException {
        File parent = dst.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        byte[] buf = new byte[16384];
        try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
            int read;
            while ((read = in.read(buf)) != -1) {
                out.write(buf, 0, read);
            }
        }
    }

    public static void deleteRecursive(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        file.delete();
    }
}

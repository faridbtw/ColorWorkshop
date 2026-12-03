package local.farid.emojiworkshop;

import android.app.WallpaperManager;
import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.UUID;
import org.json.JSONException;
import org.json.JSONObject;

final class DesignLibrary {
    private DesignLibrary() {
    }

    static File folder(Context context) {
        return new File(context.getFilesDir(), "designs");
    }

    static String id(File file) {
        String name = file.getName();
        if (!name.endsWith(".json")) throw new IllegalArgumentException("Invalid design file.");
        return UUID.fromString(name.substring(0, name.length() - 5)).toString();
    }

    static Design read(File file) throws IOException, JSONException {
        return new Design(new JSONObject(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)));
    }

    static Design load(Context context, String id) {
        if (id == null) return null;
        try {
            String safeId = UUID.fromString(id).toString();
            File live = new File(snapshotFolder(context), safeId + ".json");
            return read(live.exists() ? live : new File(folder(context), safeId + ".json"));
        } catch (IllegalArgumentException | IOException | JSONException error) {
            return null;
        }
    }

    private static File snapshotFolder(Context context) {
        return new File(context.getFilesDir(), "live-designs");
    }

    static void keepWallpaperCopy(Context context, File source, String id) throws IOException {
        File directory = snapshotFolder(context);
        Files.createDirectories(directory.toPath());
        File target = new File(directory, id + ".json");
        if (target.exists()) return;
        File stage = File.createTempFile("design-", ".tmp", directory);
        try {
            Files.copy(source.toPath(), stage.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Files.move(stage.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(stage.toPath());
        }
    }

    static void recordSelection(Context context, String id, int screens) {
        var prefs = context.getSharedPreferences("wallpaper", Context.MODE_PRIVATE).edit();
        if ((screens & WallpaperManager.FLAG_SYSTEM) != 0) prefs.putString("home", id);
        if ((screens & WallpaperManager.FLAG_LOCK) != 0) prefs.putString("lock", id);
        prefs.apply();
    }

    static String lastSelection(Context context, int screens) {
        String key = screens == WallpaperManager.FLAG_LOCK ? "lock" : "home";
        return context.getSharedPreferences("wallpaper", Context.MODE_PRIVATE).getString(key, null);
    }

    static File[] list(Context context) {
        File[] files = folder(context).listFiles((directory, name) -> name.endsWith(".json"));
        if (files == null) return new File[0];
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        return files;
    }
}

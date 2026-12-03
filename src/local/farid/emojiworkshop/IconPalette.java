package local.farid.emojiworkshop;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Color;
import android.util.Log;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class IconPalette extends JobService {
    private static final int JOB_ID = 31422;
    private static final String PACKAGE = "local.farid.emojiworkshop";
    private static final String OVERLAY = "EmojiTurtlePalette";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    static void schedule(Context context) {
        JobScheduler jobs = context.getSystemService(JobScheduler.class);
        if (jobs.getPendingJob(JOB_ID) == null) {
            jobs.schedule(new JobInfo.Builder(JOB_ID, new ComponentName(context, IconPalette.class))
                    .setPeriodic(15 * 60 * 1000L)
                    .setPersisted(true)
                    .build());
        }
    }

    static void sync(Context context) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> refresh(app));
    }

    static void sync(Context context, int color) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> tint(app, color));
    }

    @Override public boolean onStartJob(JobParameters params) {
        EXECUTOR.execute(() -> {
            try {
                refresh(this);
            } finally {
                jobFinished(params, false);
            }
        });
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        return false;
    }

    private static void refresh(Context context) {
        WallpaperColors colors = WallpaperManager.getInstance(context)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
        if (colors != null) tint(context, colors.getPrimaryColor().toArgb());
    }

    private static void tint(Context context, int seed) {
        float[] hsv = new float[3];
        Color.colorToHSV(seed, hsv);
        String bg = hex(Color.HSVToColor(new float[]{hsv[0], hsv[1], 0.33f}));
        String fg = hex(Color.HSVToColor(new float[]{hsv[0], hsv[1] * 0.58f, 0.98f}));
        String key = bg + fg;
        try {
            if (key.equals(context.getSharedPreferences("icon", MODE_PRIVATE).getString("colors", ""))
                    && root("cmd overlay list " + PACKAGE).contains("[x] com.android.shell:" + OVERLAY)) return;
            String xml = "<overlay><item target='color/turtle_icon_background' value='" + bg
                    + "'/><item target='color/turtle_icon_foreground' value='" + fg + "'/></overlay>";
            String command = "set -e; f=$(mktemp /data/local/tmp/emoji-turtle-colors.XXXXXX); "
                    + "trap 'rm -f \"$f\"' EXIT; chmod 644 \"$f\"; "
                    + "printf '%s' \"" + xml + "\" > \"$f\"; "
                    + "cmd overlay fabricate --target " + PACKAGE + " --name " + OVERLAY + " --file \"$f\"; "
                    + "cmd overlay enable --user 0 com.android.shell:" + OVERLAY;
            root(command);
            context.getSharedPreferences("icon", MODE_PRIVATE).edit().putString("colors", key).apply();
        } catch (IOException | InterruptedException error) {
            Log.w("EmojiIconPalette", "Could not refresh the turtle colors", error);
        }
    }

    private static String hex(int color) {
        return String.format(Locale.ROOT, "0x%08x", color);
    }

    private static String root(String command) throws IOException, InterruptedException {
        Process shell = new ProcessBuilder("su", "-M", "-c", command).redirectErrorStream(true).start();
        String output;
        try (var stream = shell.getInputStream()) {
            output = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
        if (shell.waitFor() != 0) throw new IOException(output.trim());
        return output;
    }
}

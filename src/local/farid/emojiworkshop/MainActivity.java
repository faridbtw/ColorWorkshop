package local.farid.emojiworkshop;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.PopupMenu;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.Callable;

public final class MainActivity extends Activity {
    private static final String GOOGLE = "com.google.android.apps.emojiwallpaper";
    private static final String GOOGLE_FILES = "/data/user/0/" + GOOGLE + "/files";
    private static final String DRAFT_FILE = "/data/user_de/0/" + GOOGLE
            + "/files/emoji_data_module/shared/EmojiData.pb";
    private static final int EDIT = 10;
    private int surface;
    private int container;
    private int foreground;
    private int muted;
    private int primary;
    private int onPrimary;
    private int tonal;
    private int onTonal;
    private String draft;
    private boolean working;
    private String message = "";
    private LinearLayout screen;
    private final WallpaperManager.OnColorsChangedListener iconColorsChanged = (colors, which) -> {
        if (colors != null && (which & WallpaperManager.FLAG_SYSTEM) != 0) {
            IconPalette.sync(this, colors.getPrimaryColor().toArgb());
        }
    };

    @Override public void onCreate(Bundle state) {
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        setTheme(dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        if (state != null) draft = state.getString("draft");
        if (!dark) {
            getWindow().getInsetsController().setSystemBarsAppearance(
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        }
        draw();
    }

    @Override protected void onStart() {
        super.onStart();
        WallpaperManager.getInstance(this).addOnColorsChangedListener(iconColorsChanged, null);
        IconPalette.schedule(this);
        IconPalette.sync(this);
    }

    @Override protected void onStop() {
        WallpaperManager.getInstance(this).removeOnColorsChangedListener(iconColorsChanged);
        super.onStop();
    }

    private void resolveColors() {
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        surface = getColor(dark ? android.R.color.system_surface_dark : android.R.color.system_surface_light);
        container = getColor(dark ? android.R.color.system_surface_container_dark : android.R.color.system_surface_container_light);
        foreground = getColor(dark ? android.R.color.system_on_surface_dark : android.R.color.system_on_surface_light);
        muted = getColor(dark ? android.R.color.system_on_surface_variant_dark : android.R.color.system_on_surface_variant_light);
        primary = getColor(dark ? android.R.color.system_primary_dark : android.R.color.system_primary_light);
        onPrimary = getColor(dark ? android.R.color.system_on_primary_dark : android.R.color.system_on_primary_light);
        tonal = getColor(dark ? android.R.color.system_secondary_container_dark : android.R.color.system_secondary_container_light);
        onTonal = getColor(dark ? android.R.color.system_on_secondary_container_dark : android.R.color.system_on_secondary_container_light);
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("draft", draft);
    }

    private File library() {
        return DesignLibrary.folder(this);
    }

    private void draw() {
        resolveColors();
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(surface);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setPadding(dp(20), dp(16), dp(20), dp(100));
        int width = Math.min(600, getResources().getConfiguration().screenWidthDp);
        scroll.addView(screen, new FrameLayout.LayoutParams(dp(width), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        setContentView(root);

        Button create = button("+  New design", primary, onPrimary, 56, this::openEditor);
        create.setContentDescription("New design");
        create.setElevation(dp(4));
        FrameLayout.LayoutParams action = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        action.setMarginEnd(dp(20) + dp(Math.max(0, (getResources().getConfiguration().screenWidthDp - width) / 2)));
        action.bottomMargin = dp(16);
        root.addView(create, action);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            var bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            scroll.setPadding(bars.left, bars.top, bars.right, 0);
            screen.setPadding(dp(20), dp(16), dp(20), dp(100) + bars.bottom);
            action.bottomMargin = dp(16) + bars.bottom;
            create.setLayoutParams(action);
            return insets;
        });
        root.requestApplyInsets();

        TextView title = text("ColorWorkshop", 36, foreground, 600);
        title.setAccessibilityHeading(true);
        title.setLetterSpacing(-0.025f);
        screen.addView(title);
        if (!message.isEmpty()) {
            TextView status = text(message, 14, onTonal, 500);
            status.setPadding(dp(16), dp(12), dp(16), dp(12));
            status.setBackground(rounded(tonal, 16));
            status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            addWithGap(screen, status, 16);
        }
        String pending = getPreferences(MODE_PRIVATE).getString("pending", null);
        if (pending != null && !working) {
            addWithGap(screen, button("Retry saving design", tonal, onTonal, 48,
                    () -> saveDesign(pending)), 8);
        }

        TextView heading = text("Saved designs", 20, foreground, 600);
        heading.setAccessibilityHeading(true);
        addWithGap(screen, heading, 28);
        File[] files = DesignLibrary.list(this);
        if (files.length == 0) {
            TextView empty = text("Your saved designs will appear here.", 16, muted, 400);
            empty.setPadding(dp(20), dp(24), dp(20), dp(24));
            empty.setBackground(rounded(container, 24));
            addWithGap(screen, empty, 12);
            return;
        }
        for (File file : files) {
            try {
                Design design = DesignLibrary.read(file);
                addDesign(file, design);
            } catch (Exception error) {
                screen.addView(text("One saved design couldn’t be read.", 15, muted, 400));
            }
        }
    }

    private void addDesign(File file, Design design) throws Exception {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.setBackground(rounded(container, 28));
        addWithGap(screen, card, 12);

        View preview = preview(design);
        card.addView(preview, new LinearLayout.LayoutParams(-1, dp(178)));

        LinearLayout controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.setPadding(dp(4), dp(8), dp(4), dp(2));
        card.addView(controls);
        Button apply = button("Preview and use", tonal, onTonal, 48, () -> showWallpaperPreview(file, design));
        controls.addView(apply, new LinearLayout.LayoutParams(0, -2, 1));
        Button menu = button("⋮", container, foreground, 48, null);
        menu.setTextSize(22);
        menu.setPadding(0, 0, 0, 0);
        menu.setContentDescription("Design options");
        menu.setOnClickListener(view -> {
            PopupMenu popup = new PopupMenu(this, view);
            popup.getMenu().add(0, 1, 0, "Save image for Flux themes");
            popup.getMenu().add(0, 2, 1, "Delete design");
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    exportDesign(design);
                    return true;
                }
                new AlertDialog.Builder(this).setMessage("Delete this saved design?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Delete", (dialog, which) -> {
                            message = file.delete() ? "Design deleted." : "This design couldn’t be deleted.";
                            draw();
                        }).show();
                return true;
            });
            popup.show();
        });
        LinearLayout.LayoutParams menuSize = new LinearLayout.LayoutParams(dp(48), -2);
        menuSize.setMarginStart(dp(8));
        controls.addView(menu, menuSize);
    }

    private void exportDesign(Design design) {
        work("Saving wallpaper image…", () -> {
            var metrics = getWindowManager().getCurrentWindowMetrics().getBounds();
            int width = Math.min(metrics.width(), metrics.height());
            int height = Math.max(metrics.width(), metrics.height());
            float downscale = Math.min(1f, 3200f / height);
            Bitmap bitmap = Bitmap.createBitmap(Math.round(downscale * width),
                    Math.round(downscale * height), Bitmap.Config.ARGB_8888);
            try {
                new PatternRenderer(design).draw(new Canvas(bitmap), bitmap.getWidth(), bitmap.getHeight(), 0);
                String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, "ColorWorkshop " + stamp + ".png");
                values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ColorWorkshop");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
                var resolver = getContentResolver();
                var uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new IOException("Android couldn’t create the image.");
                boolean ready = false;
                try {
                    try (var stream = resolver.openOutputStream(uri)) {
                        if (stream == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                            throw new IOException("Android couldn’t save the design.");
                        }
                    }
                    values.clear();
                    values.put(MediaStore.Images.Media.IS_PENDING, 0);
                    ready = resolver.update(uri, values, null, null) == 1;
                    if (!ready) throw new IOException("Android couldn’t publish the image in Photos.");
                } finally {
                    if (!ready) resolver.delete(uri, null, null);
                }
            } finally {
                bitmap.recycle();
            }
            return "Image saved in Photos. Select it while creating a new Flux theme.";
        });
    }

    private View preview(Design design) throws org.json.JSONException {
        PatternRenderer renderer = new PatternRenderer(design);
        View preview = new View(this) {
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                renderer.draw(canvas, getWidth(), getHeight(), 0);
            }
        };
        preview.setBackground(rounded(renderer.background, 22));
        preview.setClipToOutline(true);
        preview.setContentDescription("Wallpaper preview, " + design.emojiLabel());
        return preview;
    }

    private void showWallpaperPreview(File file, Design design) {
        try {
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(dp(20), dp(12), dp(20), 0);
            layout.addView(preview(design), new LinearLayout.LayoutParams(-1, dp(216)));
            TextView note = text("Choose which screen to use with Emoji Workshop’s original motion.",
                    14, muted, 400);
            addWithGap(layout, note, 12);

            AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Use this live wallpaper")
                    .setView(layout).setNegativeButton("Cancel", null).create();
            addWithGap(layout, button("Home screen", tonal, onTonal, 48, () -> {
                dialog.dismiss();
                applyDesign(file, WallpaperManager.FLAG_SYSTEM);
            }), 12);
            addWithGap(layout, button("Lock screen", tonal, onTonal, 48, () -> {
                dialog.dismiss();
                applyDesign(file, WallpaperManager.FLAG_LOCK);
            }), 6);
            addWithGap(layout, button("Home and lock screens", primary, onPrimary, 48, () -> {
                dialog.dismiss();
                applyDesign(file, WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK);
            }), 6);
            dialog.show();
        } catch (org.json.JSONException error) {
            message = "This design couldn’t be previewed.";
            draw();
        }
    }

    private void openEditor() {
        draft = UUID.randomUUID().toString();
        PersistableBundle extras = new PersistableBundle();
        extras.putString("asset_id", draft);
        Intent editor = new Intent().setClassName(GOOGLE,
                "com.google.android.apps.pixel.emojiwallpaper.customize.EmojiShareSheetActivity");
        editor.putExtra("wp_description", extras);
        try {
            startActivityForResult(editor, EDIT);
        } catch (ActivityNotFoundException error) {
            draft = null;
            message = "Google Emoji Workshop Wallpaper needs to be installed first.";
            draw();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent details) {
        super.onActivityResult(request, result, details);
        if (request != EDIT || draft == null) return;
        String edited = draft;
        draft = null;
        if (result != RESULT_OK) return;
        getPreferences(MODE_PRIVATE).edit().putString("pending", edited).apply();
        saveDesign(edited);
    }

    private void saveDesign(String edited) {
        work("Saving design…", () -> {
            Design design = Design.readDraft(root("cat " + DRAFT_FILE), edited);
            Files.createDirectories(library().toPath());
            File target = new File(library(), edited + ".json");
            File staging = new File(library(), edited + ".tmp");
            Files.write(staging.toPath(), design.data.toString().getBytes(StandardCharsets.UTF_8));
            Files.move(staging.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
            getPreferences(MODE_PRIVATE).edit().remove("pending").apply();
            return "Design saved. Your current wallpaper stays in place.";
        });
    }

    private void applyDesign(File file, int screens) {
        work("Setting live wallpaper…", () -> {
            String savedId = DesignLibrary.id(file);
            String id = UUID.nameUUIDFromBytes(("emoji-design-v2:" + savedId).getBytes(StandardCharsets.UTF_8)).toString();
            Design design = DesignLibrary.read(file);
            byte[] template = root("cat " + GOOGLE_FILES + "/emoji_category_thumbnail.jpg");
            File bridge = File.createTempFile("wallpaper-", ".jar", getCacheDir());
            File jpeg = File.createTempFile("design-", ".jpg", getCacheDir());
            try {
                Files.write(jpeg.toPath(), StockAsset.encode(design, template));
                try (var input = getAssets().open("wallpaper-bridge.jar")) {
                    Files.copy(input, bridge.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                String asset = GOOGLE_FILES + "/EmojiWallpaper/emoji_wallpaper_" + id + ".jpg";
                String code = "set -e; dir=$(mktemp -d /data/local/tmp/emoji-library.XXXXXX); "
                        + "trap 'rm -f \"$dir/bridge.jar\"; rmdir \"$dir\"' EXIT; "
                        + "chmod 755 \"$dir\"; cp " + quote(bridge.getAbsolutePath()) + " \"$dir/bridge.jar\"; "
                        + "chmod 444 \"$dir/bridge.jar\"; "
                        + "target=" + quote(asset) + "; parent=$(dirname \"$target\"); "
                        + "test -d \"$parent\" || mkdir \"$parent\"; "
                        + "chown $(stat -c %u:%g " + GOOGLE_FILES + ") \"$parent\"; "
                        + "chcon $(ls -Zd " + GOOGLE_FILES + " | cut -d' ' -f1) \"$parent\"; "
                        + "cp " + quote(jpeg.getAbsolutePath()) + " \"$target.tmp\"; "
                        + "chown $(stat -c %u:%g \"$parent\") \"$target.tmp\"; chmod 600 \"$target.tmp\"; "
                        + "chcon $(ls -Zd \"$parent\" | cut -d' ' -f1) \"$target.tmp\"; "
                        + "mv -f \"$target.tmp\" \"$target\"; "
                        + "su 2000 -c \"CLASSPATH=$dir/bridge.jar app_process /system/bin "
                        + "local.farid.emojiworkshop.ApplyWallpaper " + id + " " + screens + "\"";
                root(code);
                if ((screens & WallpaperManager.FLAG_SYSTEM) != 0) {
                    IconPalette.sync(this, design.data.getInt("BackgroundColor"));
                }
                return "ColorWorkshop is active on " + switch (screens) {
                    case WallpaperManager.FLAG_SYSTEM -> "the home screen.";
                    case WallpaperManager.FLAG_LOCK -> "the lock screen.";
                    default -> "the home and lock screens.";
                };
            } finally {
                Files.deleteIfExists(bridge.toPath());
                Files.deleteIfExists(jpeg.toPath());
            }
        });
    }

    private static String quote(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    private byte[] root(String command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder("su", "-M", "-c", command).redirectErrorStream(true).start();
        byte[] output;
        try (var stream = process.getInputStream()) {
            output = stream.readAllBytes();
        }
        if (process.waitFor() != 0) {
            String details = new String(output, StandardCharsets.UTF_8).trim();
            if (details.isEmpty() || details.toLowerCase().contains("permission denied")) {
                throw new IOException("Allow root access for ColorWorkshop in KowSU Pro, then try again.");
            }
            throw new IOException(details.split("\\R", 2)[0]);
        }
        return output;
    }

    private void work(String pending, Callable<String> job) {
        if (working) return;
        working = true;
        message = pending;
        draw();
        new Thread(() -> {
            String result;
            try {
                result = job.call();
            } catch (Exception error) {
                result = "Couldn’t finish. " + error.getMessage();
            }
            String status = result;
            runOnUiThread(() -> {
                working = false;
                message = status;
                if (!isDestroyed()) draw();
            });
        }, "emoji-wallpaper-worker").start();
    }

    private void addWithGap(LinearLayout parent, View view, int gap) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(gap);
        parent.addView(view, params);
    }

    private Button button(String label, int fill, int ink, int height, Runnable action) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(label);
        button.setTextSize(14);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setTextColor(ink);
        button.setMinHeight(dp(height));
        button.setMinimumHeight(dp(height));
        button.setMinWidth(dp(48));
        button.setPadding(dp(18), dp(8), dp(18), dp(8));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf((ink & 0x00ffffff) | 0x24000000),
                rounded(fill, height == 56 ? 20 : 24), null));
        button.setStateListAnimator(null);
        button.setEnabled(!working);
        button.setAlpha(working ? 0.55f : 1f);
        if (action != null) button.setOnClickListener(view -> action.run());
        return button;
    }

    private TextView text(String content, int size, int color, int weight) {
        TextView view = new TextView(this);
        view.setText(content);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(Typeface.DEFAULT, weight, false));
        return view;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}

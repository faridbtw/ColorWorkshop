package local.farid.emojiworkshop;

import android.app.wallpaper.WallpaperDescription;
import android.content.ComponentName;
import android.os.IBinder;
import android.os.PersistableBundle;
import java.util.UUID;

public final class ApplyWallpaper {
    private static final String GOOGLE = "com.google.android.apps.emojiwallpaper";

    public static void main(String[] args) throws Exception {
        String design = UUID.fromString(args[0]).toString();
        int screens = Integer.parseInt(args[1]);
        if (screens < 1 || screens > 3) throw new IllegalArgumentException("Invalid screen selection");
        PersistableBundle contents = new PersistableBundle();
        contents.putString("asset_id", design);
        var builder = new WallpaperDescription.Builder().setId(design).setContent(contents);
        builder.getClass().getMethod("setComponent", ComponentName.class)
                .invoke(builder, new ComponentName(GOOGLE, "com.google.android.apps.pixel.emojiwallpaper.EmojiWallpaperService"));
        IBinder binder = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "wallpaper");
        Object manager = Class.forName("android.app.IWallpaperManager$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, binder);
        Class.forName("android.app.IWallpaperManager").getMethod("setWallpaperComponentChecked",
                WallpaperDescription.class, String.class, int.class, int.class)
                .invoke(manager, builder.build(), "com.android.shell", screens, 0);
    }
}

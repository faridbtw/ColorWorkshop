package local.farid.emojiworkshop;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.app.wallpaper.WallpaperDescription;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import java.io.File;
import java.io.IOException;
import org.json.JSONException;

public final class EmojiWallpaperService extends WallpaperService {
    static final String DESIGN_ID = "design_id";

    @Override public Engine onCreateEngine() {
        return new EmojiEngine(null);
    }

    @Override public Engine onCreateEngine(WallpaperDescription description) {
        return new EmojiEngine(description == null ? null : description.getContent().getString(DESIGN_ID));
    }

    private final class EmojiEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable nextFrame = this::draw;
        private final BroadcastReceiver displayState = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                interactive = Intent.ACTION_SCREEN_ON.equals(intent.getAction());
                if (visible && interactive) draw();
                else handler.removeCallbacks(nextFrame);
            }
        };
        private String designId;
        private PatternRenderer renderer;
        private boolean ready;
        private boolean visible;
        private boolean interactive;
        private long pulseStart;

        EmojiEngine(String designId) {
            this.designId = designId;
        }

        @Override public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            if (designId == null && !isPreview()) {
                designId = DesignLibrary.lastSelection(EmojiWallpaperService.this, getWallpaperFlags());
            }
            Design design = DesignLibrary.load(EmojiWallpaperService.this, designId);
            if (design == null && isPreview()) {
                File[] files = DesignLibrary.list(EmojiWallpaperService.this);
                if (files.length > 0) {
                    try {
                        designId = DesignLibrary.id(files[0]);
                        design = DesignLibrary.load(EmojiWallpaperService.this, designId);
                    } catch (IllegalArgumentException ignored) {
                        designId = null;
                    }
                }
            }
            try {
                renderer = design == null ? new PatternRenderer() : new PatternRenderer(design);
            } catch (JSONException error) {
                renderer = new PatternRenderer();
            }
            setTouchEventsEnabled(true);
            interactive = getSystemService(PowerManager.class).isInteractive();
            IntentFilter screen = new IntentFilter(Intent.ACTION_SCREEN_ON);
            screen.addAction(Intent.ACTION_SCREEN_OFF);
            registerReceiver(displayState, screen, Context.RECEIVER_NOT_EXPORTED);
        }

        @Override public WallpaperDescription onApplyWallpaper(int which) {
            if (designId == null) return null;
            try {
                DesignLibrary.keepWallpaperCopy(EmojiWallpaperService.this,
                        new File(DesignLibrary.folder(EmojiWallpaperService.this), designId + ".json"), designId);
                DesignLibrary.recordSelection(EmojiWallpaperService.this, designId, which);
            } catch (IOException error) {
                Log.w("EmojiWallpaper", "Could not retain the previewed design.", error);
                return null;
            }
            PersistableBundle data = new PersistableBundle();
            data.putString(DESIGN_ID, designId);
            return new WallpaperDescription.Builder().setId(designId).setContent(data).build();
        }

        @Override public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            ready = true;
            draw();
            notifyColorsChanged();
        }

        @Override public void onSurfaceDestroyed(SurfaceHolder holder) {
            ready = false;
            handler.removeCallbacks(nextFrame);
            super.onSurfaceDestroyed(holder);
        }

        @Override public void onDestroy() {
            handler.removeCallbacks(nextFrame);
            unregisterReceiver(displayState);
            super.onDestroy();
        }

        @Override public void onVisibilityChanged(boolean showing) {
            visible = showing;
            if (showing) draw();
            else handler.removeCallbacks(nextFrame);
        }

        @Override public void onSurfaceRedrawNeeded(SurfaceHolder holder) {
            draw();
        }

        @Override public void onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) pulse();
            super.onTouchEvent(event);
        }

        @Override public android.os.Bundle onCommand(String action, int x, int y, int z,
                android.os.Bundle extras, boolean resultRequested) {
            if (WallpaperManager.COMMAND_TAP.equals(action)) pulse();
            return super.onCommand(action, x, y, z, extras, resultRequested);
        }

        private void pulse() {
            long now = SystemClock.uptimeMillis();
            if (visible && renderer != null && renderer.animated && now - pulseStart > 120) {
                pulseStart = now;
                draw();
            }
        }

        @Override public WallpaperColors onComputeColors() {
            if (renderer == null) return null;
            return new WallpaperColors(Color.valueOf(renderer.background), Color.valueOf(renderer.foreground), null);
        }

        private void draw() {
            handler.removeCallbacks(nextFrame);
            if (!ready || renderer == null) return;
            long now = SystemClock.uptimeMillis();
            float progress = Math.min(1f, (now - pulseStart) / 420f);
            Canvas canvas = null;
            try {
                canvas = getSurfaceHolder().lockHardwareCanvas();
                if (canvas != null) {
                    float pulse = (float) Math.sin(progress * Math.PI);
                    renderer.draw(canvas, canvas.getWidth(), canvas.getHeight(), pulse);
                }
            } catch (IllegalStateException | IllegalArgumentException ignored) {
                // Android can remove the surface before a queued frame is posted.
            } finally {
                if (canvas != null) {
                    try {
                        getSurfaceHolder().unlockCanvasAndPost(canvas);
                    } catch (IllegalStateException | IllegalArgumentException ignored) {
                        // The surface was removed while rendering.
                    }
                }
            }
            if (visible && interactive && progress < 1f) handler.postDelayed(nextFrame, 32);
        }
    }
}

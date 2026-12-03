package local.farid.emojiworkshop;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import java.util.Random;
import org.json.JSONException;

final class PatternRenderer {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String[] emojis;
    final int background;
    final int foreground;
    private final int arrangement;
    private final float scale;
    private final long seed;
    final boolean animated;

    PatternRenderer(Design design) throws JSONException {
        var values = design.data.getJSONArray("Emojis");
        emojis = new String[values.length()];
        for (int i = 0; i < emojis.length; i++) emojis[i] = values.getString(i);
        background = design.data.getInt("BackgroundColor");
        foreground = design.data.getInt("EmojiColor");
        arrangement = design.data.getInt("Pattern");
        scale = Math.max(0f, Math.min(1f, (float) design.data.getDouble("PatternScale")));
        seed = design.data.getLong("RandomSeed");
        animated = design.data.optBoolean("IsLive", true);
        preparePaint();
    }

    PatternRenderer() {
        emojis = new String[]{"🐢", "✨"};
        background = 0xff204b3e;
        foreground = 0xffd7f2d6;
        arrangement = 0;
        scale = 0.35f;
        seed = 10;
        animated = true;
        preparePaint();
    }

    private void preparePaint() {
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setColor(foreground);
        paint.setColorFilter(new PorterDuffColorFilter(foreground, PorterDuff.Mode.SRC_IN));
    }

    void draw(Canvas canvas, int width, int height, float motion) {
        canvas.drawColor(background);
        if (emojis.length == 0 || width <= 0 || height <= 0) return;
        float spacing = width * (0.105f + 0.21f * scale);
        paint.setTextSize(spacing * (0.58f + 0.12f * motion));
        float baseline = -(paint.ascent() + paint.descent()) / 2;
        Random random = new Random(seed);
        for (int row = 0; row * spacing < height + spacing; row++) {
            float offset = arrangement == 0 ? spacing / 2 : (row % 2 == 0 ? 0 : spacing / 2);
            for (int column = -1; column * spacing < width + spacing; column++) {
                float x = column * spacing + offset;
                float y = (row + 0.5f) * spacing;
                if (arrangement == 3) {
                    x += (random.nextFloat() - 0.5f) * spacing * 0.45f;
                    y += (random.nextFloat() - 0.5f) * spacing * 0.45f;
                }
                String emoji = emojis[Math.floorMod(row * 3 + column, emojis.length)];
                float angle = arrangement == 4 ? ((row + column) % 2 == 0 ? -20 : 20) : 0;
                if (angle == 0) {
                    canvas.drawText(emoji, x, y + baseline, paint);
                } else {
                    canvas.save();
                    canvas.rotate(angle, x, y);
                    canvas.drawText(emoji, x, y + baseline, paint);
                    canvas.restore();
                }
            }
        }
    }
}

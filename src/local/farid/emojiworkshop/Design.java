package local.farid.emojiworkshop;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Design {
    final JSONObject data;

    Design(JSONObject data) {
        this.data = data;
    }

    static Design readDraft(byte[] bytes, String draft) throws IOException, JSONException {
        ByteArrayInputStream input = new ByteArrayInputStream(bytes);
        Map<Integer, Object> fields = new HashMap<>();
        List<String> emojis = new ArrayList<>();
        while (input.available() > 0) {
            long tag = readVarint(input);
            int field = (int) (tag >>> 3);
            int wire = (int) (tag & 7);
            Object value;
            switch (wire) {
                case 0: value = readVarint(input); break;
                case 1: value = input.readNBytes(8); break;
                case 2:
                    long length = readVarint(input);
                    if (length < 0 || length > input.available()) throw new IOException("Incomplete draft.");
                    value = new String(input.readNBytes((int) length), StandardCharsets.UTF_8);
                    break;
                case 5:
                    byte[] f = input.readNBytes(4);
                    if (f.length != 4) throw new IOException("Incomplete draft.");
                    value = Float.intBitsToFloat((f[0] & 255) | ((f[1] & 255) << 8)
                            | ((f[2] & 255) << 16) | ((f[3] & 255) << 24));
                    break;
                default: throw new IOException("Emoji Workshop saved an unsupported draft format.");
            }
            fields.put(field, value);
            if (field == 29 && value instanceof String) emojis.add((String) value);
        }
        if (!draft.equals(fields.get(27)) || emojis.isEmpty()) {
            throw new IOException("No new design was saved. Choose an emoji and tap the checkmark in the editor.");
        }
        JSONObject json = new JSONObject();
        String[] names = {"Version", "EmojiColor", "BackgroundColor", "Pattern", "PatternScale",
                "CanvasWidth", "CanvasHeight", "RandomSeed"};
        int[] ids = {28, 30, 31, 32, 33, 34, 35, 36};
        for (int i = 0; i < names.length; i++) {
            if (!(fields.get(ids[i]) instanceof Number)) throw new IOException("The design is incomplete.");
            json.put(names[i], fields.get(ids[i]));
        }
        json.put("IsLive", Long.valueOf(1).equals(fields.get(37)));
        json.put("Emojis", new JSONArray(emojis));
        return new Design(json);
    }

    private static long readVarint(ByteArrayInputStream input) throws IOException {
        long value = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            int b = input.read();
            if (b < 0) throw new IOException("Incomplete draft.");
            value |= (long) (b & 127) << shift;
            if ((b & 128) == 0) return value;
        }
        throw new IOException("Invalid draft.");
    }

    String emojiLabel() throws JSONException {
        JSONArray items = data.getJSONArray("Emojis");
        StringBuilder label = new StringBuilder();
        for (int i = 0; i < items.length(); i++) label.append(items.getString(i)).append(' ');
        return label.toString().trim();
    }
}

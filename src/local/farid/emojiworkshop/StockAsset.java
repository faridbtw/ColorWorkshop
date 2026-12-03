package local.farid.emojiworkshop;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;

final class StockAsset {
    private StockAsset() {
    }

    static byte[] encode(Design design, byte[] template) throws IOException, JSONException {
        if (template.length < 2 || (template[0] & 255) != 255 || (template[1] & 255) != 216) {
            throw new IOException("Emoji Workshop’s wallpaper template is missing.");
        }
        StringBuilder xml = new StringBuilder(
                "<x:xmpmeta xmlns:x=\"adobe:ns:meta/\"><rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\">"
                + "<rdf:Description rdf:about=\"\" xmlns:ew=\"http://ns.google.com/emojiwallpaper/1.0/\">");
        for (String key : new String[]{"Version", "EmojiColor", "BackgroundColor", "Pattern",
                "PatternScale", "CanvasWidth", "CanvasHeight", "RandomSeed"}) {
            xml.append("<ew:").append(key).append('>').append(design.data.getString(key))
                    .append("</ew:").append(key).append('>');
        }
        xml.append("<ew:IsLive>").append(design.data.optBoolean("IsLive", true) ? "True" : "False")
                .append("</ew:IsLive><ew:Emojis><rdf:Seq>");
        var emojis = design.data.getJSONArray("Emojis");
        for (int i = 0; i < emojis.length(); i++) {
            xml.append("<rdf:li>").append(escape(emojis.getString(i))).append("</rdf:li>");
        }
        xml.append("</rdf:Seq></ew:Emojis></rdf:Description></rdf:RDF></x:xmpmeta>");
        byte[] segment = ("http://ns.adobe.com/xap/1.0/\0" + xml).getBytes(StandardCharsets.UTF_8);
        int size = segment.length + 2;
        if (size > 65535) throw new IOException("The saved design is too large.");
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        jpeg.write(template, 0, 2);
        jpeg.write(255);
        jpeg.write(225);
        jpeg.write(size >>> 8);
        jpeg.write(size & 255);
        jpeg.write(segment);
        jpeg.write(template, 2, template.length - 2);
        return jpeg.toByteArray();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}

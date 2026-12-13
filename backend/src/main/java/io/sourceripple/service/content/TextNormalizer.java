package io.sourceripple.service.content;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextNormalizer {

    private static final Pattern ZERO_WIDTH = Pattern.compile("[\\u200B-\\u200D\\u2060\\uFEFF\\u00AD]");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\u00A0\\u2007\\u202F]+");
    private static final Pattern DASHES = Pattern.compile("-{2,}");

    private TextNormalizer() {}

    public static String normalize(String text) {
        if (text == null) {
            return "";
        }

        String nfc = Normalizer.normalize(text, Normalizer.Form.NFC);
        String visible = ZERO_WIDTH.matcher(nfc).replaceAll("");
        return WHITESPACE.matcher(visible).replaceAll(" ").trim();
    }

    // Latin letters lose their accents and anything outside a to z becomes a dash, as before, so existing keys
    // stay the same. Letters and digits of other scripts are kept with their marks, so 認証 or বিল get a key of
    // their own instead of falling back to a position.
    public static String slugify(String text) {
        String decomposed = Normalizer.normalize(normalize(text), Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
        StringBuilder slug = new StringBuilder(decomposed.length());
        boolean otherScript = false;

        for (int i = 0; i < decomposed.length(); ) {
            int point = decomposed.codePointAt(i);
            i += Character.charCount(point);

            if ((point >= 'a' && point <= 'z') || (point >= '0' && point <= '9')) {
                slug.appendCodePoint(point);
                otherScript = false;
            } else if (isMark(point)) {
                // Accents on Latin letters are dropped. Vowel signs and voicing marks of other scripts are kept.
                if (otherScript) {
                    slug.appendCodePoint(point);
                }
            } else if (Character.isLetterOrDigit(point) && isOtherScript(point)) {
                slug.appendCodePoint(point);
                otherScript = true;
            } else if (Character.isLetterOrDigit(point) && otherScript && isSharedScript(point)) {
                // Shared signs such as the Japanese long vowel ー belong to the word around them.
                slug.appendCodePoint(point);
            } else {
                slug.append('-');
                otherScript = false;
            }
        }

        String collapsed = DASHES.matcher(slug).replaceAll("-").replaceAll("(^-+|-+$)", "");
        return Normalizer.normalize(collapsed, Normalizer.Form.NFC);
    }

    private static boolean isOtherScript(int point) {
        Character.UnicodeScript script = Character.UnicodeScript.of(point);
        return script != Character.UnicodeScript.LATIN && !isSharedScript(point);
    }

    private static boolean isSharedScript(int point) {
        Character.UnicodeScript script = Character.UnicodeScript.of(point);
        return script == Character.UnicodeScript.COMMON || script == Character.UnicodeScript.INHERITED;
    }

    private static boolean isMark(int point) {
        int type = Character.getType(point);
        return type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK;
    }

    public static String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}

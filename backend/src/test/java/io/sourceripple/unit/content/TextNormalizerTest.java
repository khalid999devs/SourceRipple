package io.sourceripple.unit.content;

import static org.assertj.core.api.Assertions.assertThat;

import io.sourceripple.service.content.TextNormalizer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TextNormalizerTest {

    // These keys come from the slug code before non-Latin scripts were kept. Changing one breaks the
    // dependencies already pinned to it.
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Parameters          | parameters
            Café Résumé         | cafe-resume
            Straße & Co.        | stra-e-co
            Hawaiʻi             | hawai-i
            v2.0 — Breaking     | v2-0-breaking
            ＡＰＩ Keys          | api-keys
            İstanbul            | istanbul
            Ærø ½ size          | r-1-2-size
            Request body (JSON) | request-body-json
            """)
    void latinHeadingsKeepTheKeysTheyHad(String heading, String key) {
        assertThat(TextNormalizer.slugify(heading)).isEqualTo(key);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            認証                 | 認証
            サーバー設定           | サーバー設定
            ガイド               | ガイド
            বিল ও পেমেন্ট          | বিল-ও-পেমেন্ট
            সংস্করণ ৩            | সংস্করণ-৩
            Ограничения         | ограничения
            المصادقة            | المصادقة
            Webhook の設定       | webhook-の設定
            """)
    void otherScriptsKeepTheirLettersMarksAndDigits(String heading, String key) {
        assertThat(TextNormalizer.slugify(heading)).isEqualTo(key);
    }
}

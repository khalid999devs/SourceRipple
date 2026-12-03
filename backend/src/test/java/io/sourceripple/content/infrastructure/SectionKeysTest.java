package io.sourceripple.content.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SectionKeysTest {

    @Test
    void duplicateKeysCannotCollideWithAnExistingSuffix() {
        SectionKeys keys = new SectionKeys();
        assertThat(keys.assign("docs")).isEqualTo("docs");
        assertThat(keys.assign("docs-2")).isEqualTo("docs-2");
        assertThat(keys.assign("docs")).isEqualTo("docs-3");
    }

    @Test
    void longKeysAreBoundedAndRepeatable() {
        String longKey = "a".repeat(750);
        SectionKeys keys = new SectionKeys();
        String first = keys.assign(longKey);
        assertThat(first).hasSizeLessThanOrEqualTo(500);
        assertThat(keys.assign(longKey)).isNotEqualTo(first);
        assertThat(new SectionKeys().assign(longKey)).isEqualTo(first);
    }
}

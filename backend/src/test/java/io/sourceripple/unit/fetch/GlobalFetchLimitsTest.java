package io.sourceripple.unit.fetch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.sourceripple.service.fetch.GlobalFetchLimits;
import org.junit.jupiter.api.Test;

class GlobalFetchLimitsTest {

    @Test
    void initializeReturnsTheSameInstanceForTheSameLimits() {
        GlobalFetchLimits first = GlobalFetchLimits.initialize(TestFetchLimits.builder());
        GlobalFetchLimits second = GlobalFetchLimits.initialize(TestFetchLimits.builder());

        assertThat(second).isSameAs(first).isSameAs(GlobalFetchLimits.getInstance());
    }

    @Test
    void initializeRefusesDifferentLimitsOnceBuilt() {
        GlobalFetchLimits.initialize(TestFetchLimits.builder());

        assertThatThrownBy(() -> GlobalFetchLimits.initialize(TestFetchLimits.builder().maxRedirects(9)))
                .isInstanceOf(IllegalStateException.class);
    }


    @Test
    void openApiFilesMayBeLargerThanPages() {
        long sixteen = 16L * 1024 * 1024;
        GlobalFetchLimits limits = GlobalFetchLimits.detached(TestFetchLimits.builder().apiDocumentBytes(sixteen));

        assertThat(limits.compressedCap("application/json")).isEqualTo(sixteen);
        assertThat(limits.decodedCap("text/plain")).isEqualTo(sixteen);
        assertThat(limits.decodedCap("Application/YAML")).isEqualTo(sixteen);
        assertThat(limits.compressedCap("text/html")).isEqualTo(2L * 1024 * 1024);
        assertThat(limits.decodedCap("text/html")).isEqualTo(5L * 1024 * 1024);
        assertThat(limits.decodedCap(null)).isEqualTo(5L * 1024 * 1024);
    }

    @Test
    void withoutADocumentLimitEveryTypeKeepsThePageCaps() {
        GlobalFetchLimits limits = GlobalFetchLimits.detached(TestFetchLimits.builder());

        assertThat(limits.decodedCap("application/json")).isEqualTo(5L * 1024 * 1024);
    }
}

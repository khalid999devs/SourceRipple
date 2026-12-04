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

}

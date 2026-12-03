package io.sourceripple.impact.application.triage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

import io.sourceripple.impact.domain.model.ReviewStatus;
import io.sourceripple.shared.api.error.status.ConflictException;
import org.junit.jupiter.api.Test;

class ImpactReviewServiceTest {

    @Test
    void acceptsResolutionReopeningAndDismissalWithANote() {
        assertThatCode(() -> ImpactReviewService.validateTransition(ReviewStatus.NEW, ReviewStatus.RESOLVED, null))
                .doesNotThrowAnyException();
        assertThatCode(() -> ImpactReviewService.validateTransition(ReviewStatus.RESOLVED, ReviewStatus.INVESTIGATING, null))
                .doesNotThrowAnyException();
        assertThatCode(() -> ImpactReviewService.validateTransition(ReviewStatus.INVESTIGATING, ReviewStatus.DISMISSED, "Duplicate"))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsInvalidTransitionsAndDismissalWithoutAReason() {
        assertThatThrownBy(() -> ImpactReviewService.validateTransition(ReviewStatus.RESOLVED, ReviewStatus.NEW, null))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> ImpactReviewService.validateTransition(ReviewStatus.NEW, ReviewStatus.DISMISSED, " "))
                .isInstanceOf(ConflictException.class);
    }
}

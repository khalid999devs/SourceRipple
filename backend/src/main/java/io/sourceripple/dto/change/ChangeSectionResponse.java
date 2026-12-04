package io.sourceripple.dto.change;

import io.sourceripple.entity.ChangeEventSection;
import io.sourceripple.entity.ChangeEventSection.DiffOp;
import io.sourceripple.entity.enums.ChangeType;
import io.sourceripple.entity.enums.MatchState;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "Evidence")
public record ChangeSectionResponse(
        String key,
        String title,
        ChangeType type,
        MatchState matchState,
        String oldText,
        String newText,
        List<DiffOp> diffOps) {

    public static ChangeSectionResponse from(ChangeEventSection section) {
        return new ChangeSectionResponse(
                section.getSectionKey(),
                section.getTitle(),
                section.getChangeType(),
                section.getMatchState(),
                section.getOldText(),
                section.getNewText(),
                section.getDiffOps());
    }
}

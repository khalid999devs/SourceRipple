package io.sourceripple.dto.watch;

import io.sourceripple.repository.SourceVersionRepository.VersionSummary;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "Version")
public record VersionResponse(
        UUID versionId, Instant fetchedAt, String title, String contentSha256, long byteCount, int httpStatus) {

    public static VersionResponse from(VersionSummary version) {
        return new VersionResponse(
                version.getVersionId(),
                version.getFetchedAt(),
                version.getTitle(),
                version.getContentSha256(),
                version.getByteCount(),
                version.getHttpStatus());
    }
}

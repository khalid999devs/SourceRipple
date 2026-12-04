package io.sourceripple.service.project;

import java.util.UUID;

public interface ProjectArchiveListener {

    void onArchived(UUID projectId);
}

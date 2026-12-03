package io.sourceripple.notify.application;

import io.sourceripple.impact.domain.model.Impact;
import io.sourceripple.notify.domain.ChangeNotification.Change;
import io.sourceripple.notify.domain.ChangeNotification.Target;
import io.sourceripple.notify.domain.ImpactNotification;
import io.sourceripple.notify.domain.NotificationChannel;
import io.sourceripple.notify.domain.SourceChangeNotification;
import io.sourceripple.source.domain.model.Watch;
import io.sourceripple.source.domain.model.WatchMode;
import io.sourceripple.workspace.domain.Project;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationDispatcher {

    private final List<NotificationChannel> channels;

    @Autowired
    public NotificationDispatcher(InAppChannel inApp, WebhookChannel webhooks) {
        this(List.of(inApp, webhooks));
    }

    NotificationDispatcher(List<NotificationChannel> channels) {
        this.channels = List.copyOf(channels);
    }

    /** Runs inside the change transaction so notifications and outbox rows commit with the event. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void dispatchChange(Change change, String sourceUrl, Collection<Watch> watches, List<Impact> impacts,
            Set<String> changedSections) {
        Map<UUID, Watch> watchByProject = new LinkedHashMap<>();
        watches.forEach(watch -> watchByProject.putIfAbsent(watch.getProject().getId(), watch));

        Map<UUID, List<Impact>> byProject = new LinkedHashMap<>();
        impacts.forEach(impact -> byProject.computeIfAbsent(impact.getProject().getId(), id -> new ArrayList<>())
                .add(impact));
        byProject.forEach((projectId, projectImpacts) -> {
            Project project = projectImpacts.getFirst().getProject();
            Target target = target(project, watchByProject.get(projectId), sourceUrl);
            List<ImpactNotification.Item> items = projectImpacts.stream().map(NotificationDispatcher::item).toList();
            channels.forEach(channel -> new ImpactNotification(channel, change, target, items).send());
        });

        for (Watch watch : watchByProject.values()) {
            List<String> relevant = relevantSections(watch, changedSections);
            if (!watch.isNotifyOnChange() || relevant.isEmpty()) {
                continue;
            }
            Target target = target(watch.getProject(), watch, sourceUrl);
            channels.forEach(channel ->
                    new SourceChangeNotification(channel, change, target, watch.getId(), relevant).send());
        }
    }

    static List<String> relevantSections(Watch watch, Set<String> changedSections) {
        if (watch.getMode() != WatchMode.SECTIONS) {
            return changedSections.stream().sorted().toList();
        }
        return watch.getSectionKeys().stream().filter(changedSections::contains).sorted().toList();
    }

    private static Target target(Project project, Watch watch, String sourceUrl) {
        String label = watch != null && watch.getName() != null && !watch.getName().isBlank()
                ? watch.getName() : sourceUrl;
        return new Target(project.getOrganization().getId(), project.getId(), project.getName(), label);
    }

    private static ImpactNotification.Item item(Impact impact) {
        return new ImpactNotification.Item(impact.getId(), impact.getDependency().getExternalId(),
                impact.getDependency().getSectionKey(), impact.getMatchConfidence().name(),
                impact.getReviewStatus().name());
    }
}

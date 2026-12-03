# Bridge

A change notification has two parts that vary independently:
- **What it says:** an impact was detected, or a watched source changed.
- **How it travels:** an in-app inbox row, or a signed webhook outbox row.

`ChangeNotification` is the abstraction and holds a `NotificationChannel` implementor. With two message kinds and two channels there are four combinations, but only four small classes and no subclass per pair. A third channel (email, for example) would be one more `NotificationChannel`; neither message class would change.

```mermaid
classDiagram
    class ChangeNotification {
        <<abstract>>
        -channel NotificationChannel
        +send()
        +kind() NotificationKind
        +eventType() String
        +message() String
        +details() Map
    }
    class NotificationChannel {
        <<interface>>
        +deliver(notification)
    }
    ChangeNotification <|-- ImpactNotification
    ChangeNotification <|-- SourceChangeNotification
    ChangeNotification o--> NotificationChannel : bridge
    NotificationChannel <|.. InAppChannel
    NotificationChannel <|.. WebhookChannel
    InAppChannel --> NotificationRepository : one row per member
    WebhookChannel --> WebhookDeliveryRepository : one outbox row per endpoint
    NotificationDispatcher ..> ChangeNotification : builds and sends
    NotificationDispatcher --> NotificationChannel : every channel
```

## Call path

1. `CheckOutcomeService` records a CHANGED result.
2. In the same transaction it calls `NotificationDispatcher.dispatchChange`.
3. For each affected project and each channel, the dispatcher builds an `ImpactNotification` or `SourceChangeNotification` and calls `send()`. `send()` hands the notification to `channel.deliver(this)`.
4. `WebhookChannel` only writes outbox rows. `DeliveryService` signs and sends them after commit.

## Evidence

[U27 · NotificationDispatcherTest](../../backend/src/test/java/io/sourceripple/notify/application/NotificationDispatcherTest.java)
- `bothNotificationKindsReachBothChannels` sends both notification kinds through two recording channels and checks all four combinations.
- `sectionsWatchIsNotifiedOnlyWhenOneOfItsSectionsChanged` covers the section filter.

[I12 · WebhookDeliveryIT](../../backend/src/test/java/io/sourceripple/notify/api/WebhookDeliveryIT.java)
follows the webhook side from an outbox row to a signed delivery.

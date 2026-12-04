package io.sourceripple.service.notification;

/** Bridge implementor: how a notification travels, independent of what it says. */
public interface NotificationChannel {

    void deliver(ChangeNotification notification);
}

package io.sourceripple.service.notification;

// Bridge pattern, implementor side. It decides how a notification travels, whatever it says.
public interface NotificationChannel {

    void deliver(ChangeNotification notification);
}

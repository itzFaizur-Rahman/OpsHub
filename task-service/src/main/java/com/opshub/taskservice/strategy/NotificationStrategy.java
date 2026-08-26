package com.opshub.taskservice.strategy;

public interface NotificationStrategy {
    void sendNotification(String recipient, String message);
    String getChannelName();
}

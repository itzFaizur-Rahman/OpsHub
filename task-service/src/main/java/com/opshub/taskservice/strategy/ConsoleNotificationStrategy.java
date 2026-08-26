package com.opshub.taskservice.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component("consoleNotificationStrategy")
public class ConsoleNotificationStrategy implements NotificationStrategy {

    private static final Logger log = LoggerFactory.getLogger(ConsoleNotificationStrategy.class);

    @Override
    public void sendNotification(String recipient, String message) {
        log.info("[CONSOLE NOTIFICATION] Recipient: {} | Message: {}", recipient, message);
    }

    @Override
    public String getChannelName() {
        return "CONSOLE";
    }
}

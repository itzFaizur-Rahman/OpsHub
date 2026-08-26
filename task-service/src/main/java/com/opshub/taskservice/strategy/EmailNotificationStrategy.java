package com.opshub.taskservice.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component("emailNotificationStrategy")
public class EmailNotificationStrategy implements NotificationStrategy {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationStrategy.class);

    @Override
    public void sendNotification(String recipient, String message) {
        // Simulated email notification dispatch (stub)
        log.info("[EMAIL NOTIFICATION STUB] To: {} | Subject: OpsHub Task Alert | Body: {}", recipient, message);
    }

    @Override
    public String getChannelName() {
        return "EMAIL";
    }
}

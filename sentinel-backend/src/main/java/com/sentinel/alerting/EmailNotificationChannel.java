package com.sentinel.alerting;

import com.sentinel.model.Alert;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EmailNotificationChannel implements NotificationChannel {
    
    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationChannel.class);

    @Override
    public void send(Alert alert) {
        logger.info("Sending Email Alert: [{}] {} - {}", alert.severity(), alert.ruleName(), alert.message());
    }
}

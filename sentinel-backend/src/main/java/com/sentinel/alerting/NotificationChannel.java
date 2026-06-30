package com.sentinel.alerting;

import com.sentinel.model.Alert;

public interface NotificationChannel {
    void send(Alert alert);
}

package com.vetrdv.notificationservice.health;

import com.vetrdv.notificationservice.repositories.NotificationRepository;
import com.vetrdv.notificationservice.repositories.TemplateRepository;
import com.vetrdv.notificationservice.entities.TypeNotif;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Reports that the notification domain capabilities are wired in the application.
 * MongoDB connectivity remains covered by Spring Boot's MongoHealthIndicator.
 */
@Component("notificationServiceHealthIndicator")
public class NotificationServiceHealthIndicator implements HealthIndicator {

    private final NotificationRepository notificationRepository;
    private final TemplateRepository templateRepository;




















    public NotificationServiceHealthIndicator(
            NotificationRepository notificationRepository,
            TemplateRepository templateRepository) {
        this.notificationRepository = notificationRepository;
        this.templateRepository = templateRepository;
    }

    @Override
    public Health health() {
        int supportedNotificationTypes = TypeNotif.values().length;
        if (notificationRepository == null || templateRepository == null
                || supportedNotificationTypes == 0) {
            return Health.down()
                    .withDetail("reason", "A required notification capability is not configured")
                    .build();
        }

        return Health.up()
                .withDetail("notifications", "repository configured")
                .withDetail("templates", "repository configured")
                .withDetail("supportedNotificationTypes", supportedNotificationTypes)
                .build();
    }
}

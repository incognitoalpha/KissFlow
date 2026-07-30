package com.ibpa.notification.dto;

import com.ibpa.notification.entity.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class NotificationDto {
    private UUID id;
    private NotificationType type;
    private String title;
    private String message;
    private String relatedEntityType;
    private UUID relatedEntityId;
    private boolean read;
    private Instant createdAt;
    private Instant readAt;
}

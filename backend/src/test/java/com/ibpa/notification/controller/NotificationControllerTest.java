package com.ibpa.notification.controller;

import com.ibpa.notification.dto.NotificationDto;
import com.ibpa.notification.entity.Notification;
import com.ibpa.notification.entity.NotificationType;
import com.ibpa.notification.mapper.NotificationMapper;
import com.ibpa.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private NotificationMapper notificationMapper;

    @InjectMocks
    private NotificationController controller;

    @Test
    void getUnreadCount_usesAuthenticatedPrincipalName() {
        UUID userId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(userId.toString(), null, List.of());
        when(notificationService.getUnreadCount(userId)).thenReturn(4L);

        ResponseEntity<Map<String, Long>> response = controller.getUnreadCount(auth);

        assertEquals(4L, response.getBody().get("unreadCount"));
        verify(notificationService).getUnreadCount(userId);
    }

    @Test
    void markAsRead_passesUserIdForOwnershipCheck() {
        UUID userId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(userId.toString(), null, List.of());

        ResponseEntity<Void> response = controller.markAsRead(notificationId, auth);

        assertEquals(204, response.getStatusCode().value());
        verify(notificationService).markAsRead(notificationId, userId);
    }

    @Test
    void getNotifications_returnsPage() {
        UUID userId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(userId.toString(), null, List.of());
        Notification notification = Notification.builder()
                .id(UUID.randomUUID())
                .type(NotificationType.TASK_ASSIGNED)
                .title("Title")
                .message("Message")
                .build();
        NotificationDto dto = NotificationDto.builder().id(notification.getId()).title("Title").build();
        var pageable = PageRequest.of(0, 20);
        when(notificationService.getUserNotifications(userId, pageable))
                .thenReturn(new PageImpl<>(List.of(notification)));
        when(notificationMapper.toDto(notification)).thenReturn(dto);

        ResponseEntity<?> response = controller.getNotifications(auth, pageable);

        assertEquals(200, response.getStatusCode().value());
        verify(notificationMapper).toDto(notification);
    }
}

package com.ibpa.notification.service;

import com.ibpa.auth.entity.User;
import com.ibpa.common.exception.NotFoundException;
import com.ibpa.notification.entity.Notification;
import com.ibpa.notification.entity.NotificationType;
import com.ibpa.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void createNotification_withValidData_savesNotification() {
        User user = new User();
        user.setId(UUID.randomUUID());
        UUID taskId = UUID.randomUUID();

        Notification savedNotification = Notification.builder()
                .id(UUID.randomUUID())
                .user(user)
                .type(NotificationType.TASK_ASSIGNED)
                .title("Test Title")
                .message("Test Message")
                .relatedEntityType("TASK")
                .relatedEntityId(taskId)
                .read(false)
                .build();

        when(notificationRepository.save(any(Notification.class))).thenReturn(savedNotification);

        Notification result = notificationService.createNotification(
                user,
                NotificationType.TASK_ASSIGNED,
                "Test Title",
                "Test Message",
                "TASK",
                taskId
        );

        assertNotNull(result);
        assertEquals(NotificationType.TASK_ASSIGNED, result.getType());
        assertEquals("Test Title", result.getTitle());
        assertEquals("Test Message", result.getMessage());
        assertFalse(result.isRead());

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification captured = captor.getValue();
        assertEquals(user, captured.getUser());
        assertEquals(NotificationType.TASK_ASSIGNED, captured.getType());
        assertEquals("TASK", captured.getRelatedEntityType());
        assertEquals(taskId, captured.getRelatedEntityId());
    }

    @Test
    void getUserNotifications_returnsPagedResults() {
        UUID userId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);

        Notification notification = Notification.builder()
                .id(UUID.randomUUID())
                .type(NotificationType.SLA_BREACH)
                .title("SLA Breach")
                .message("Task breached SLA")
                .read(false)
                .build();

        Page<Notification> page = new PageImpl<>(List.of(notification));
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable)).thenReturn(page);

        Page<Notification> result = notificationService.getUserNotifications(userId, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals(notification.getId(), result.getContent().get(0).getId());
        verify(notificationRepository).findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    @Test
    void getUnreadCount_returnsCorrectCount() {
        UUID userId = UUID.randomUUID();
        when(notificationRepository.countUnreadByUserId(userId)).thenReturn(5L);

        long count = notificationService.getUnreadCount(userId);

        assertEquals(5L, count);
        verify(notificationRepository).countUnreadByUserId(userId);
    }

    @Test
    void markAsRead_withExistingNotification_marksAsRead() {
        UUID notificationId = UUID.randomUUID();
        User owner = new User();
        owner.setId(UUID.randomUUID());
        Notification notification = Notification.builder()
                .id(notificationId)
                .user(owner)
                .type(NotificationType.TASK_ASSIGNED)
                .title("Test")
                .message("Test")
                .read(false)
                .build();

        when(notificationRepository.findById(notificationId)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(notification);

        notificationService.markAsRead(notificationId, notification.getUser().getId());

        assertTrue(notification.isRead());
        assertNotNull(notification.getReadAt());
        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsRead_withNonExistentNotification_throwsNotFound() {
        UUID notificationId = UUID.randomUUID();
        when(notificationRepository.findById(notificationId)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> notificationService.markAsRead(notificationId, UUID.randomUUID()));

        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void markAsRead_forAnotherUser_throwsNotFoundAndDoesNotSave() {
        UUID notificationId = UUID.randomUUID();
        User owner = new User();
        owner.setId(UUID.randomUUID());
        Notification notification = Notification.builder()
                .id(notificationId)
                .user(owner)
                .type(NotificationType.TASK_ASSIGNED)
                .title("Test")
                .message("Test")
                .read(false)
                .build();

        when(notificationRepository.findById(notificationId)).thenReturn(Optional.of(notification));

        assertThrows(NotFoundException.class,
                () -> notificationService.markAsRead(notificationId, UUID.randomUUID()));

        assertFalse(notification.isRead());
        verify(notificationRepository, never()).save(any(Notification.class));
    }

    @Test
    void markAllAsRead_returnsUpdatedCount() {
        UUID userId = UUID.randomUUID();
        when(notificationRepository.markAllAsReadByUserId(userId)).thenReturn(3);

        int count = notificationService.markAllAsRead(userId);

        assertEquals(3, count);
        verify(notificationRepository).markAllAsReadByUserId(userId);
    }
}

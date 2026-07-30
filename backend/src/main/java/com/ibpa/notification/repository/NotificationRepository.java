package com.ibpa.notification.repository;

import com.ibpa.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Page<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("SELECT COUNT(n) FROM Notification n WHERE n.user.id = :userId AND n.read = false")
    long countUnreadByUserId(UUID userId);

    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE notifications SET is_read = true, read_at = CURRENT_TIMESTAMP WHERE user_id = :userId AND is_read = false", nativeQuery = true)
    int markAllAsReadByUserId(UUID userId);
}

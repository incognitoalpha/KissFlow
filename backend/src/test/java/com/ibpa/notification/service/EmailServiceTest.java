package com.ibpa.notification.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    @Test
    void sendEmail_withValidData_sendsEmail() {
        String to = "user@example.com";
        String subject = "Test Subject";
        String body = "Test body content";

        emailService.sendEmail(to, subject, body);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertArrayEquals(new String[]{to}, sent.getTo());
        assertEquals(subject, sent.getSubject());
        assertEquals(body, sent.getText());
    }

    @Test
    void sendEmail_withNullRecipient_skipsEmail() {
        emailService.sendEmail(null, "Subject", "Body");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendEmail_withEmptyRecipient_skipsEmail() {
        emailService.sendEmail("", "Subject", "Body");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendEmail_withBlankRecipient_skipsEmail() {
        emailService.sendEmail("   ", "Subject", "Body");

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendEmail_whenMailSenderThrows_logsErrorButDoesNotThrow() {
        doThrow(new RuntimeException("SMTP connection failed"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertDoesNotThrow(() ->
            emailService.sendEmail("user@example.com", "Subject", "Body")
        );

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}

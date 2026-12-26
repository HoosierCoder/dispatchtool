package com.hoosiercoder.dispatchtool.email.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class EmailServiceImplTest {

    @Test
    @DisplayName("sendTenantWelcomeEmail should execute safely without SMTP server")
    void sendTenantWelcomeEmail_withoutSmtp() {
        EmailServiceImpl emailService = new EmailServiceImpl(null);
        emailService.sendTenantWelcomeEmail("client@example.com", "Client Corp", "client-corp", "admin", "K9#mQ2$xPL");
        // Succeeds via log fallback without throwing exception
    }

    @Test
    @DisplayName("sendTenantWelcomeEmail should dispatch SimpleMailMessage when JavaMailSender is present")
    void sendTenantWelcomeEmail_withSmtp() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailServiceImpl emailService = new EmailServiceImpl(mailSender);

        emailService.sendTenantWelcomeEmail("client@example.com", "Client Corp", "client-corp", "admin", "K9#mQ2$xPL");

        verify(mailSender, times(1)).send(any(org.springframework.mail.SimpleMailMessage.class));
    }
}

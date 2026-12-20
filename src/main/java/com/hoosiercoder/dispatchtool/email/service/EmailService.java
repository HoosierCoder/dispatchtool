package com.hoosiercoder.dispatchtool.email.service;

public interface EmailService {
    void sendTenantWelcomeEmail(String toEmail, String companyName, String tenantId, String username, String temporaryPassword);
}

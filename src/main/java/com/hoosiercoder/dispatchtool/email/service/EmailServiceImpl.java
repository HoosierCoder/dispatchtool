package com.hoosiercoder.dispatchtool.email.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@dispatchtool.com}")
    private String fromEmail;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Autowired
    public EmailServiceImpl(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendTenantWelcomeEmail(String toEmail, String companyName, String tenantId, String username, String temporaryPassword) {
        String loginUrl = baseUrl + "/" + tenantId + "/login";

        // Always print clean console log output for local development & testing
        logger.info("\n==========================================================================" +
                "\n  📧 OUTGOING TENANT WELCOME EMAIL (DEV LOG MODE)" +
                "\n==========================================================================" +
                "\n  To:                  {}" +
                "\n  Organization:        {}" +
                "\n  Tenant ID:           {}" +
                "\n  Login URL:           {}" +
                "\n  Username:            {}" +
                "\n  Temporary Password:  {}" +
                "\n==========================================================================",
                toEmail, companyName, tenantId, loginUrl, username, temporaryPassword);

        // Send real email if JavaMailSender is configured
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromEmail);
                message.setTo(toEmail);
                message.setSubject("Welcome to Dispatch - Account Onboarding for " + companyName);
                message.setText("Welcome to Dispatch!\n\n" +
                        "Your organization (" + companyName + ") has been provisioned.\n\n" +
                        "Workspace URL: " + loginUrl + "\n" +
                        "Username: " + username + "\n" +
                        "Temporary Password: " + temporaryPassword + "\n\n" +
                        "Please log in and update your password upon first access.");
                mailSender.send(message);
                logger.info("Successfully dispatched email via SMTP to {}", toEmail);
            } catch (Exception e) {
                logger.warn("SMTP mail delivery failed ({}), relying on console dev notification.", e.getMessage());
            }
        }
    }
}

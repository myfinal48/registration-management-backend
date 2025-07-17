package com._projects.registration.service.email;

public interface EmailService {
    void sendEmail(String to, String subject, String body);
    void sendEmailWithAttachment(String to, String subject, String body, byte[] pdfAttachment, String attachmentFileName);
}

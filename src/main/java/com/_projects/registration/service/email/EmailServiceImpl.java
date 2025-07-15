package com._projects.registration.service.email;


import com._projects.registration.model.email.EmailHistory;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.retry.annotation.Retryable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {
    private static final Logger logger = LoggerFactory.getLogger(EmailServiceImpl.class);
    private final JavaMailSender mailSender;
    @Autowired
    private EmailHistoryService emailHistoryService;

    @Override
    @Async
    @Retryable(value = Exception.class, maxAttemptsExpression = "${email.retry.maxAttempts:3}", backoff = @org.springframework.retry.annotation.Backoff(delayExpression = "${email.retry.delay:2000}"))
    public void sendEmail(String to, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(subject);
        message.setText(body);
        boolean success = true;
        String error = null;
        try {
            mailSender.send(message);
        } catch (Exception e) {
            success = false;
            error = e.getMessage();
            logger.error("[AsyncEmail] Error sending email to {}: {}", to, e.getMessage(), e);
            throw e;
        } finally {
            emailHistoryService.saveHistory(EmailHistory.builder()
                    .recipient(to)
                    .subject(subject)
                    .body(body)
                    .sentAt(LocalDateTime.now())
                    .success(success)
                    .errorMessage(error)
                    .build());
        }
    }

    // Nouvelle méthode pour les emails avec pièce jointe PDF
    @Override
    @Async
    @Retryable(value = Exception.class, maxAttemptsExpression = "${email.retry.maxAttempts:3}", backoff = @org.springframework.retry.annotation.Backoff(delayExpression = "${email.retry.delay:2000}"))
    public void sendEmailWithAttachment(
            String to,
            String subject,
            String body,
            byte[] pdfAttachment,
            String attachmentFileName
    ) {
        boolean success = true;
        String error = null;
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true);

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body);

            // Ajout de la pièce jointe PDF
            helper.addAttachment(
                    attachmentFileName,
                    new ByteArrayResource(pdfAttachment),
                    "application/pdf"
            );

            mailSender.send(message);
        } catch (MessagingException | RuntimeException e) {
            success = false;
            error = e.getMessage();
            logger.error("[AsyncEmail] Error sending email with attachment to {}: {}", to, e.getMessage(), e);
            throw new RuntimeException("Échec de l'envoi de l'email avec pièce jointe", e);
        } finally {
            emailHistoryService.saveHistory(EmailHistory.builder()
                    .recipient(to)
                    .subject(subject)
                    .body(body)
                    .sentAt(LocalDateTime.now())
                    .success(success)
                    .errorMessage(error)
                    .build());
        }
    }
}


package com.messenger.app.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserEmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public void notifyPasswordChanged(String email, String displayName) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || email == null || email.isBlank()) {
            log.info("Password change email skipped: mail sender is not configured");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject("Пароль в Веб-мессенджере изменён");
            message.setText("Здравствуйте, " + (displayName != null ? displayName : "") +
                    ". Администратор изменил пароль вашей учётной записи.");
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Could not send password change email to {}: {}", email, e.getMessage());
        }
    }
}

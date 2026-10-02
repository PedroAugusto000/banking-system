package io.gitlab.pedroaugusto000.bankingsystem.application.email;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.SendEmailException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService{

    private final JavaMailSender mailSender;

    public EmailServiceImpl(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendEmail(String recipient, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(body);
            message.setFrom("noreply@bankinhsystem.com");

            mailSender.send(message);
        } catch (MailException e) {
            throw new SendEmailException();
        }
    }
}

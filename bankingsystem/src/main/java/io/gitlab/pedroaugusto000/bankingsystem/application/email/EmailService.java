package io.gitlab.pedroaugusto000.bankingsystem.application.email;

public interface EmailService {

    void sendEmail(String recipient, String subject, String body);
}

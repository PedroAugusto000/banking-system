package io.gitlab.pedroaugusto000.bankingsystem.application.notification;

public interface NotificationService {

    void sendDuplicateRegistrationAlert(String recipient);
    void sendActivationEmail(String recipient, String activationToken);
    void sendCodeEmailChange(String recipient, String changeCode);
    void sendAccountCodeClosure(String recipient, String codeClosure);
    void sendEmailChangeAlert(String recipient);
    void resendActivationCode(String recipient, String resendActivationCode);
}

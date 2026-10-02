package io.gitlab.pedroaugusto000.bankingsystem.application.notification;

import io.gitlab.pedroaugusto000.bankingsystem.application.email.EmailService;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final EmailService emailService;

    public NotificationServiceImpl(EmailService emailService) {
        this.emailService = emailService;
    }

    @Override
    public void sendDuplicateRegistrationAlert(String recipient) {
        String body = """
            Hello,
            
            We detected an attempt to create a new account using your CPF.
            
            If you made this request, you can safely ignore this email.
            
            If you did not request this registration, we recommend that you 
            review your account activity and make sure your credentials are secure.
            
            For security reasons, no account was created.
            
            Regards,
            Support Team
            """;

        emailService.sendEmail(recipient, "Security Alert: Registration Attempt", body);
    }

    @Override
    public void sendActivationEmail(String recipient, String activationToken) {
        String body = """
                Hello,
                
                Your account has been successfully created.
                
                To activate your account, please use the following activation token:
                
                %s
                
                This token can only be used to activate your account and may expire
                after a limited period of time.
                
                If you did not create this account, please contact our support team.
                
                Regards,
                Support Team
                """.formatted(activationToken);

        emailService.sendEmail(
                recipient,
                "Activate Your Account",
                body
        );
    }
}

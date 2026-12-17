package io.gitlab.pedroaugusto000.bankingsystem.application.notification;

import io.gitlab.pedroaugusto000.bankingsystem.application.email.EmailService;
import org.springframework.stereotype.Service;

@Service
public   class NotificationServiceImpl implements NotificationService {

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

    @Override
    public void sendCodeEmailChange(String recipient, String changeCode) {
        String body = """
            Hello,
            
            We received a request to change the email address associated with your account.
            
            To confirm this change, please use the following verification code:
            
            %s
            
            This code is valid for a limited period of time and can only be used to confirm this email change.
            
            If you did not request this change, please ignore this email and make sure your account credentials are secure.
            
            For security reasons, your email address will not be changed without successful verification.
            
            Regards,
            Support Team
            """.formatted(changeCode);

        emailService.sendEmail(
                recipient,
                "Email Change Verification",
                body
        );
    }

    @Override
    public void sendAccountCodeClosure(String recipient, String codeClosure) {
        String body = """
        Hello,
        
        We received a request to close your account.
        
        To confirm the account closure, please use the following verification code:
        
        %s
        
        This code is valid for a limited period of time and can only be used to confirm
        the closure of your account.
        
        If you did not request to close your account, please ignore this email and make
        sure your account credentials are secure.
        
        For security reasons, your account will not be closed without successful verification.
        
        Regards,
        Support Team
        """.formatted(codeClosure);

        emailService.sendEmail(
                recipient,
                "Account Closure Verification",
                body
        );
    }

    @Override
    public void sendEmailChangeAlert(String recipient) {
        String body = """
            Hello,
            
            We are writing to inform you that the email address associated with your account has been successfully changed.
            
            If you authorized this change, no further action is required on your part.
            
            If you did not request or authorize this modification, please contact our support team immediately, as your account may be compromised.
            
            Regards,
            Support Team
            """;

        emailService.sendEmail(
                recipient,
                "Security Alert: Email Address Changed",
                body
        );
    }

    @Override
    public void resendActivationCode(String recipient, String resendActivationCode) {
        String body = """
            Hello,

            We received a request to resend your account activation code.

            To activate your account, please use the following activation token:

            %s

            This token can only be used to activate your account and may expire
            after a limited period of time.

            If you did not request this code, please ignore this email.

            Regards,
            Support Team
            """.formatted(resendActivationCode);

        emailService.sendEmail(
                recipient,
                "Account Activation Code",
                body
        );
    }
}

package io.gitlab.pedroaugusto000.bankingsystem.auth.exception;

public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Cpf or password invalid.");
    }

    public InvalidCredentialsException(String message) {
        super(message);
    }
}

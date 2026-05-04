package tn.esprit.backendmawalni.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class AccountAlreadyExistsException extends RuntimeException {
    public AccountAlreadyExistsException() {
        super("An account is already associated with your email address. You cannot open a second account.");
    }
    public AccountAlreadyExistsException(String message) {
        super(message);
    }
}

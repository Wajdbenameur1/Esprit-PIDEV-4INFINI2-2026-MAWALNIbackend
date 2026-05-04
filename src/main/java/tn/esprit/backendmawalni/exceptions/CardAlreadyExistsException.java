package tn.esprit.backendmawalni.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class CardAlreadyExistsException extends RuntimeException {
    public CardAlreadyExistsException() {
        super("A card is already linked to this account.");
    }
    public CardAlreadyExistsException(String message) {
        super(message);
    }
}

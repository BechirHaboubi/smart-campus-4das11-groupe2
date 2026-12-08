package tn.esprit.evenements.exception;

public class RemoteResponseException extends RuntimeException {
    public RemoteResponseException(String message) {
        super(message);
    }

    public RemoteResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}

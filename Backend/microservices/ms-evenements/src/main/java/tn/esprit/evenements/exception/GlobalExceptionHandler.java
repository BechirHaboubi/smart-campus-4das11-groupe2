package tn.esprit.evenements.exception;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(FeignException.Unauthorized.class)
    public ProblemDetail handleRemoteUnauthorized(FeignException.Unauthorized e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED,
                "Authentification refusée par ms-reservations");
    }

    @ExceptionHandler(FeignException.Forbidden.class)
    public ProblemDetail handleRemoteForbidden(FeignException.Forbidden e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "Accès refusé par ms-reservations");
    }

    @ExceptionHandler(RemoteResourceNotFoundException.class)
    public ProblemDetail handleRemoteResourceNotFound(RemoteResourceNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ResourceNotAvailableException.class)
    public ProblemDetail handleResourceNotAvailable(ResourceNotAvailableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler(RemoteResponseException.class)
    public ProblemDetail handleRemoteResponse(RemoteResponseException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, e.getMessage());
    }

    @ExceptionHandler(RemoteServiceUnavailableException.class)
    public ProblemDetail handleRemoteServiceUnavailable(RemoteServiceUnavailableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }
}

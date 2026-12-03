package tn.fst.achat.reglement.exceptions;

/** A required call to another microservice failed (after retries / circuit breaker). */
public class DependencyUnavailableException extends RuntimeException {

    public DependencyUnavailableException(String message) {
        super(message);
    }
}

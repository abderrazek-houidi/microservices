package tn.fst.achat.reglement.controllers;

import org.hibernate.exception.JDBCConnectionException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.reglement.exceptions.DependencyUnavailableException;
import tn.fst.achat.reglement.exceptions.FactureNotFoundException;
import tn.fst.achat.reglement.exceptions.InvalidPaymentException;
import tn.fst.achat.reglement.exceptions.ReglementNotFoundException;

@RestControllerAdvice
@Slf4j
public class ReglementExceptionHandler {

    @ExceptionHandler({ReglementNotFoundException.class, FactureNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(InvalidPaymentException.class)
    public ProblemDetail handleInvalid(InvalidPaymentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    /** External dependency failure: the database cannot be reached. */
    @ExceptionHandler({
            CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class,
            JDBCConnectionException.class
    })
    public ProblemDetail handleDatabaseDown(Exception exception) {
        log.error("Database unavailable: {}", exception.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "The database is temporarily unavailable. The service reconnects automatically.");
        problem.setProperty("dependency", "mysql/reglement_db");
        return problem;
    }

    /** Another microservice could not answer (after retries / circuit breaker). */
    @ExceptionHandler(DependencyUnavailableException.class)
    public ProblemDetail handleDependency(DependencyUnavailableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
        problem.setProperty("fallback", true);
        return problem;
    }
}

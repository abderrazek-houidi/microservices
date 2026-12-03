package tn.fst.achat.fournisseur.controllers;

import org.hibernate.exception.JDBCConnectionException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.fournisseur.exceptions.FournisseurNotFoundException;
import tn.fst.achat.fournisseur.exceptions.SecteurActiviteNotFoundException;

@RestControllerAdvice
@Slf4j
public class FournisseurExceptionHandler {

    @ExceptionHandler({FournisseurNotFoundException.class, SecteurActiviteNotFoundException.class})
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConflict(DataIntegrityViolationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "This record is still referenced by other data and cannot be changed or deleted");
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
                "The supplier database is temporarily unavailable. The service reconnects automatically.");
        problem.setProperty("dependency", "mysql/fournisseur_db");
        return problem;
    }
}

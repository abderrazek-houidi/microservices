package tn.fst.achat.product.controllers;

import org.hibernate.exception.JDBCConnectionException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.exceptions.CategorieProduitNotFoundException;
import tn.fst.achat.product.exceptions.ProduitNotFoundException;
import tn.fst.achat.product.exceptions.StockNotFoundException;
import tn.fst.achat.product.exceptions.StockServiceUnavailableException;

@RestControllerAdvice
@Slf4j
public class ProduitExceptionHandler {

    @ExceptionHandler({
            ProduitNotFoundException.class,
            CategorieProduitNotFoundException.class,
            StockNotFoundException.class
    })
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /** Rate limiter: more than 5 requests per second. */
    @ExceptionHandler(RequestNotPermitted.class)
    public ProblemDetail handleRateLimit(RequestNotPermitted exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests: the product API accepts 5 requests per second");
        problem.setProperty("rateLimiter", "productApi");
        return problem;
    }

    @ExceptionHandler(StockServiceUnavailableException.class)
    public ProblemDetail handleStockUnavailable(StockServiceUnavailableException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    /** External dependency failure: the product database cannot be reached. */
    @ExceptionHandler({
            CannotCreateTransactionException.class,
            DataAccessResourceFailureException.class,
            JDBCConnectionException.class
    })
    public ProblemDetail handleDatabaseDown(Exception exception) {
        log.error("Database unavailable: {}", exception.getMessage());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "The product database is temporarily unavailable. The service reconnects automatically.");
        problem.setProperty("dependency", "mysql/product_db");
        return problem;
    }
}

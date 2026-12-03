package tn.fst.achat.product.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import tn.fst.achat.product.exceptions.CategorieProduitNotFoundException;
import tn.fst.achat.product.exceptions.ProduitNotFoundException;
import tn.fst.achat.product.exceptions.StockNotFoundException;

@RestControllerAdvice
public class ProduitExceptionHandler {

    @ExceptionHandler({
            ProduitNotFoundException.class,
            CategorieProduitNotFoundException.class,
            StockNotFoundException.class
    })
    public ProblemDetail handleNotFound(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }
}

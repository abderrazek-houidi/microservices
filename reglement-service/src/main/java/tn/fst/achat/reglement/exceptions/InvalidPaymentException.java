package tn.fst.achat.reglement.exceptions;

/** Business rule violation (archived invoice, amount above what is due...). */
public class InvalidPaymentException extends RuntimeException {

    public InvalidPaymentException(String message) {
        super(message);
    }
}

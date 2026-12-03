package tn.fst.achat.facture.exceptions;

public class FactureNotFoundException extends RuntimeException {

    public FactureNotFoundException(Object id) {
        super("Facture not found with id: " + id);
    }
}

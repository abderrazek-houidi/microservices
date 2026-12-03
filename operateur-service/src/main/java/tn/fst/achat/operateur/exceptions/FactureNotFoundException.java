package tn.fst.achat.operateur.exceptions;

public class FactureNotFoundException extends RuntimeException {

    public FactureNotFoundException(Long id) {
        super("Facture not found with id: " + id);
    }
}

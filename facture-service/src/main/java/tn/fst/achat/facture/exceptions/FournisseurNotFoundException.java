package tn.fst.achat.facture.exceptions;

public class FournisseurNotFoundException extends RuntimeException {

    public FournisseurNotFoundException(Object id) {
        super("Fournisseur not found with id: " + id);
    }
}

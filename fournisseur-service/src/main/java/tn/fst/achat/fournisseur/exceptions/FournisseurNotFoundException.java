package tn.fst.achat.fournisseur.exceptions;

public class FournisseurNotFoundException extends RuntimeException {

    public FournisseurNotFoundException(Long id) {
        super("Fournisseur not found with id: " + id);
    }
}

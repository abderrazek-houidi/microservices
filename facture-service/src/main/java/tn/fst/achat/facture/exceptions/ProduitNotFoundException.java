package tn.fst.achat.facture.exceptions;

public class ProduitNotFoundException extends RuntimeException {

    public ProduitNotFoundException(Object id) {
        super("Produit not found with id: " + id);
    }
}

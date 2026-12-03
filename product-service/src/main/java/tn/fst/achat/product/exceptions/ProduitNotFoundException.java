package tn.fst.achat.product.exceptions;

public class ProduitNotFoundException extends RuntimeException {

    public ProduitNotFoundException(Long produitId) {
        super("Produit not found with id: " + produitId);
    }
}

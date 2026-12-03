package tn.fst.achat.fournisseur.exceptions;

public class SecteurActiviteNotFoundException extends RuntimeException {

    public SecteurActiviteNotFoundException(Long id) {
        super("Secteur activite not found with id: " + id);
    }
}

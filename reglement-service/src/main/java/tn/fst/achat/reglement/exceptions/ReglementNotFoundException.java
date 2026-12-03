package tn.fst.achat.reglement.exceptions;

public class ReglementNotFoundException extends RuntimeException {

    public ReglementNotFoundException(Long id) {
        super("Reglement not found with id: " + id);
    }
}

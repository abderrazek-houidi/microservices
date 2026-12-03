package tn.fst.achat.operateur.exceptions;

public class OperateurNotFoundException extends RuntimeException {

    public OperateurNotFoundException(Long id) {
        super("Operateur not found with id: " + id);
    }
}

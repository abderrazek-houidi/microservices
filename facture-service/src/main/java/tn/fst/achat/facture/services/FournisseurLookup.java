package tn.fst.achat.facture.services;

import tn.fst.achat.facture.clients.FournisseurDto;

/** Supplier fetched from fournisseur-service, or a degraded answer from the fallback. */
public record FournisseurLookup(FournisseurDto fournisseur, String status, String message) {

    public static FournisseurLookup available(FournisseurDto fournisseur) {
        return new FournisseurLookup(fournisseur, "AVAILABLE", null);
    }

    public static FournisseurLookup unavailable(String message) {
        return new FournisseurLookup(null, "UNAVAILABLE", message);
    }

    public boolean isAvailable() {
        return "AVAILABLE".equals(status);
    }
}

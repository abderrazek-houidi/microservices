package tn.fst.achat.product.services;

import java.util.Collection;
import java.util.List;

import tn.fst.achat.product.entities.Produit;

public interface IProduitService {

    List<Produit> searchProduits(String search, Long categorieId, Float minPrix, Float maxPrix);

    Produit retrieveProduit(Long produitId);

    List<Produit> retrieveProduits(Collection<Long> ids);

    Produit addProduit(Produit produit, Long categorieProduitId);

    Produit updateProduit(Produit produit, Long categorieProduitId);

    void deleteProduit(Long produitId);

    Produit assignProduitToStock(Long produitId, Long stockId);

    Produit assignProduitToCategorie(Long produitId, Long categorieProduitId);
}

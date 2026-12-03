package tn.fst.achat.product.services;

import java.util.List;

import tn.fst.achat.product.entities.CategorieProduit;

public interface ICategorieProduitService {

    List<CategorieProduit> retrieveAllCategorieProduits();

    CategorieProduit retrieveCategorieProduit(Long id);

    CategorieProduit addCategorieProduit(CategorieProduit categorieProduit);

    CategorieProduit updateCategorieProduit(CategorieProduit categorieProduit);

    void deleteCategorieProduit(Long id);
}

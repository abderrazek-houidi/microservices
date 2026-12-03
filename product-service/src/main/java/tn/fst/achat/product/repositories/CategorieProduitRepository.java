package tn.fst.achat.product.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import tn.fst.achat.product.entities.CategorieProduit;

public interface CategorieProduitRepository extends JpaRepository<CategorieProduit, Long> {
}

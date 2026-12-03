package tn.fst.achat.product.repositories;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.fst.achat.product.entities.Produit;

public interface ProduitRepository extends JpaRepository<Produit, Long> {

    /** Loads the category in the same query (the response needs its label). */
    @Override
    @EntityGraph(attributePaths = "categorieProduit")
    Optional<Produit> findById(Long id);

    /** Used by other services (facture-service) to load several products in one call. */
    @EntityGraph(attributePaths = "categorieProduit")
    List<Produit> findByIdProduitIn(Collection<Long> ids);

    /** Search box + filters: every parameter is optional. */
    @Query("""
            select p from Produit p left join fetch p.categorieProduit c
            where (:search is null
                   or lower(p.libelleProduit) like lower(concat('%', :search, '%'))
                   or lower(p.codeProduit) like lower(concat('%', :search, '%')))
              and (:categorieId is null or c.idCategorieProduit = :categorieId)
              and (:minPrix is null or p.prix >= :minPrix)
              and (:maxPrix is null or p.prix <= :maxPrix)
            order by p.idProduit
            """)
    List<Produit> search(@Param("search") String search,
                         @Param("categorieId") Long categorieId,
                         @Param("minPrix") Float minPrix,
                         @Param("maxPrix") Float maxPrix);
}

package tn.fst.achat.fournisseur.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.fst.achat.fournisseur.entities.CategorieFournisseur;
import tn.fst.achat.fournisseur.entities.Fournisseur;

public interface FournisseurRepository extends JpaRepository<Fournisseur, Long> {

    /** Search box + category filter: both optional. */
    @Query("""
            select f from Fournisseur f
            where (:search is null
                   or lower(f.libelle) like lower(concat('%', :search, '%'))
                   or lower(f.code) like lower(concat('%', :search, '%')))
              and (:categorie is null or f.categorieFournisseur = :categorie)
            order by f.idFournisseur
            """)
    List<Fournisseur> search(@Param("search") String search, @Param("categorie") CategorieFournisseur categorie);
}

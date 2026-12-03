package tn.fst.achat.operateur.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.fst.achat.operateur.entities.Operateur;

public interface OperateurRepository extends JpaRepository<Operateur, Long> {

    @Query("""
            select o from Operateur o
            where :search is null
               or lower(o.nom) like lower(concat('%', :search, '%'))
               or lower(o.prenom) like lower(concat('%', :search, '%'))
            order by o.idOperateur
            """)
    List<Operateur> search(@Param("search") String search);

    @Query("select o from Operateur o join o.factureIds f where f = :factureId")
    List<Operateur> findByFacture(@Param("factureId") Long factureId);
}

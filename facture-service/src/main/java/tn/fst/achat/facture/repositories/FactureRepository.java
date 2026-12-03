package tn.fst.achat.facture.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.fst.achat.facture.entities.Facture;

public interface FactureRepository extends JpaRepository<Facture, Long> {

    /** Filters for the invoice list: every parameter is optional. */
    @Query("""
            select distinct f from Facture f
            where (:archivee is null or f.archivee = :archivee)
              and (:fournisseurId is null or f.fournisseurId = :fournisseurId)
              and (:dateFrom is null or f.dateCreationFacture >= :dateFrom)
              and (:dateTo is null or f.dateCreationFacture <= :dateTo)
            order by f.idFacture
            """)
    List<Facture> search(@Param("archivee") Boolean archivee, @Param("fournisseurId") Long fournisseurId,
                         @Param("dateFrom") LocalDate dateFrom, @Param("dateTo") LocalDate dateTo);

    List<Facture> findByFournisseurIdOrderByIdFacture(Long fournisseurId);

    @Query("""
            select coalesce(sum(f.montantFacture), 0) from Facture f
            where f.dateCreationFacture between :startDate and :endDate
              and (f.archivee is null or f.archivee = false)
            """)
    double totalBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}

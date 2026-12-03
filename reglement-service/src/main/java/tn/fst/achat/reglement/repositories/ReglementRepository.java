package tn.fst.achat.reglement.repositories;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import tn.fst.achat.reglement.entities.Reglement;

public interface ReglementRepository extends JpaRepository<Reglement, Long> {

    @Query("""
            select r from Reglement r
            where (:payee is null or r.payee = :payee)
              and (:factureId is null or r.factureId = :factureId)
            order by r.idReglement
            """)
    List<Reglement> search(@Param("payee") Boolean payee, @Param("factureId") Long factureId);

    List<Reglement> findByFactureIdOrderByIdReglement(Long factureId);

    @Query("select coalesce(sum(r.montantPaye), 0) from Reglement r where r.factureId = :factureId")
    double totalPaidForFacture(@Param("factureId") Long factureId);

    @Query("select coalesce(sum(r.montantPaye), 0) from Reglement r where r.dateReglement between :startDate and :endDate")
    double revenueBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}

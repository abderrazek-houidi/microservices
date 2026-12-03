package tn.fst.achat.stock.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import tn.fst.achat.stock.entities.Stock;

public interface StockRepository extends JpaRepository<Stock, Long> {

    @Query("select s from Stock s where s.qte < s.qteMin")
    List<Stock> findStocksBelowMinimumQuantity();

    List<Stock> findByLibelleStockContainingIgnoreCase(String libelle);
}

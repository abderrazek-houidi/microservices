package tn.fst.achat.stock.services;

import java.util.List;

import tn.fst.achat.stock.entities.Stock;

public interface IStockService {

    List<Stock> retrieveAllStocks(String search);

    Stock retrieveStock(Long stockId);

    Stock addStock(Stock stock);

    Stock updateStock(Stock stock);

    void deleteStock(Long stockId);

    List<Stock> retrieveLowStocks();
}

package tn.fst.achat.stock.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.stock.entities.Stock;
import tn.fst.achat.stock.exceptions.StockNotFoundException;
import tn.fst.achat.stock.repositories.StockRepository;

@Service
@Slf4j
public class StockServiceImpl implements IStockService {

    private final StockRepository stockRepository;

    public StockServiceImpl(StockRepository stockRepository) {
        this.stockRepository = stockRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Stock> retrieveAllStocks(String search) {
        List<Stock> stocks = (search == null || search.isBlank())
                ? stockRepository.findAll()
                : stockRepository.findByLibelleStockContainingIgnoreCase(search.trim());
        log.info("Retrieved {} stocks", stocks.size());
        return stocks;
    }

    @Override
    @Transactional(readOnly = true)
    public Stock retrieveStock(Long stockId) {
        return stockRepository.findById(stockId)
                .orElseThrow(() -> new StockNotFoundException(stockId));
    }

    @Override
    @Transactional
    public Stock addStock(Stock stock) {
        Stock saved = stockRepository.save(stock);
        log.info("Stock '{}' added with id {}", saved.getLibelleStock(), saved.getIdStock());
        return saved;
    }

    @Override
    @Transactional
    public Stock updateStock(Stock stock) {
        Stock existing = retrieveStock(stock.getIdStock());
        existing.setLibelleStock(stock.getLibelleStock());
        existing.setQte(stock.getQte());
        existing.setQteMin(stock.getQteMin());
        log.info("Updated stock {}", existing.getIdStock());
        return stockRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteStock(Long stockId) {
        if (!stockRepository.existsById(stockId)) {
            throw new StockNotFoundException(stockId);
        }
        stockRepository.deleteById(stockId);
        log.info("Deleted stock {}", stockId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Stock> retrieveLowStocks() {
        return stockRepository.findStocksBelowMinimumQuantity();
    }
}

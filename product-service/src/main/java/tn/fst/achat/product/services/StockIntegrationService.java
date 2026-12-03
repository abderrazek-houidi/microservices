package tn.fst.achat.product.services;

import org.springframework.stereotype.Service;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.clients.StockClient;
import tn.fst.achat.product.clients.StockDto;
import tn.fst.achat.product.exceptions.StockNotFoundException;

/**
 * Every call from product-service to stock-service goes through this class.
 */
@Service
@Slf4j
public class StockIntegrationService {

    private final StockClient stockClient;

    public StockIntegrationService(StockClient stockClient) {
        this.stockClient = stockClient;
    }

    public StockDto getStock(Long stockId) {
        try {
            return stockClient.getStock(stockId);
        } catch (FeignException.NotFound e) {
            throw new StockNotFoundException(stockId);
        }
    }
}

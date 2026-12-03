package tn.fst.achat.stock.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.fst.achat.stock.dto.StockRequest;
import tn.fst.achat.stock.dto.StockResponse;
import tn.fst.achat.stock.entities.Stock;
import tn.fst.achat.stock.services.IStockService;

@RestController
@RequestMapping("/stocks")
@Tag(name = "Stocks", description = "Stock inventory management")
public class StockRestController {

    private final IStockService stockService;

    public StockRestController(IStockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    @Operation(summary = "List stocks, optionally filtered by label")
    public List<StockResponse> getStocks(@RequestParam(required = false) String search) {
        return stockService.retrieveAllStocks(search).stream().map(StockRestController::toResponse).toList();
    }

    @GetMapping("/{stockId}")
    @Operation(summary = "Get a stock by id")
    public StockResponse retrieveStock(@PathVariable Long stockId) {
        return toResponse(stockService.retrieveStock(stockId));
    }

    @GetMapping("/low")
    @Operation(summary = "Stocks whose quantity is below the minimum")
    public List<StockResponse> lowStocks() {
        return stockService.retrieveLowStocks().stream().map(StockRestController::toResponse).toList();
    }

    @PostMapping
    @Operation(summary = "Create a stock")
    public ResponseEntity<StockResponse> addStock(@Valid @RequestBody StockRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(stockService.addStock(toEntity(request))));
    }

    @PutMapping("/{stockId}")
    @Operation(summary = "Update a stock")
    public StockResponse modifyStock(@PathVariable Long stockId, @Valid @RequestBody StockRequest request) {
        Stock stock = toEntity(request);
        stock.setIdStock(stockId);
        return toResponse(stockService.updateStock(stock));
    }

    @DeleteMapping("/{stockId}")
    @Operation(summary = "Delete a stock")
    public ResponseEntity<Void> removeStock(@PathVariable Long stockId) {
        stockService.deleteStock(stockId);
        return ResponseEntity.noContent().build();
    }

    private static Stock toEntity(StockRequest request) {
        Stock stock = new Stock();
        stock.setLibelleStock(request.libelleStock());
        stock.setQte(request.qte());
        stock.setQteMin(request.qteMin());
        return stock;
    }

    static StockResponse toResponse(Stock stock) {
        return new StockResponse(stock.getIdStock(), stock.getLibelleStock(), stock.getQte(), stock.getQteMin(),
                stock.getQte() < stock.getQteMin());
    }
}

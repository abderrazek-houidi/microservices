package tn.fst.achat.stock.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.fst.achat.stock.chaos.ChaosMode;
import tn.fst.achat.stock.chaos.ChaosState;
import tn.fst.achat.stock.entities.Stock;
import tn.fst.achat.stock.exceptions.StockNotFoundException;
import tn.fst.achat.stock.repositories.StockRepository;

class StockServiceImplTest {

    private StockRepository repository;
    private StockServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(StockRepository.class);
        service = new StockServiceImpl(repository);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void searchUsesLabelFilterOnlyWhenGiven() {
        service.retrieveAllStocks("  ware ");
        verify(repository).findByLibelleStockContainingIgnoreCase("ware");

        service.retrieveAllStocks(" ");
        verify(repository).findAll();
    }

    @Test
    void updateChangesExistingStock() {
        when(repository.findById(1L)).thenReturn(Optional.of(new Stock(1L, "Old", 1, 1)));

        Stock updated = service.updateStock(new Stock(1L, "New", 50, 5));

        assertThat(updated.getLibelleStock()).isEqualTo("New");
        assertThat(updated.getQte()).isEqualTo(50);
    }

    @Test
    void unknownStockIsReported() {
        when(repository.findById(9L)).thenReturn(Optional.empty());
        when(repository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.retrieveStock(9L)).isInstanceOf(StockNotFoundException.class);
        assertThatThrownBy(() -> service.deleteStock(9L)).isInstanceOf(StockNotFoundException.class);
    }

    @Test
    void lowStocksComeFromRepository() {
        when(repository.findStocksBelowMinimumQuantity()).thenReturn(List.of(new Stock(3L, "Spare", 3, 15)));
        assertThat(service.retrieveLowStocks()).hasSize(1);
    }

    @Test
    void chaosStateCanBeSetAndReset() {
        ChaosState chaos = new ChaosState();
        chaos.set(ChaosMode.SLOW, 6000);
        assertThat(chaos.getMode()).isEqualTo(ChaosMode.SLOW);
        chaos.reset();
        assertThat(chaos.getMode()).isEqualTo(ChaosMode.NONE);
    }
}

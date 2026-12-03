package tn.fst.achat.product.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.fst.achat.product.clients.StockDto;
import tn.fst.achat.product.entities.Produit;
import tn.fst.achat.product.exceptions.CategorieProduitNotFoundException;
import tn.fst.achat.product.exceptions.ProduitNotFoundException;
import tn.fst.achat.product.exceptions.StockServiceUnavailableException;
import tn.fst.achat.product.repositories.CategorieProduitRepository;
import tn.fst.achat.product.repositories.ProduitRepository;
import tn.fst.achat.product.resilience.StockLookup;

class ProduitServiceImplTest {

    private ProduitRepository produits;
    private CategorieProduitRepository categories;
    private StockIntegrationService stock;
    private ProduitServiceImpl service;

    @BeforeEach
    void setUp() {
        produits = mock(ProduitRepository.class);
        categories = mock(CategorieProduitRepository.class);
        stock = mock(StockIntegrationService.class);
        service = new ProduitServiceImpl(produits, categories, stock);
        when(produits.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void assignToStockChecksTheStockInStockService() {
        Produit p = new Produit();
        p.setIdProduit(1L);
        when(produits.findById(1L)).thenReturn(Optional.of(p));
        when(stock.lookupStock(2L)).thenReturn(StockLookup.available(new StockDto(2L, "Main", 5, 1, false)));

        assertThat(service.assignProduitToStock(1L, 2L).getStockId()).isEqualTo(2L);
    }

    @Test
    void assignToStockIsRefusedWhenStockServiceIsDown() {
        Produit p = new Produit();
        when(produits.findById(1L)).thenReturn(Optional.of(p));
        when(stock.lookupStock(2L)).thenReturn(StockLookup.unavailable("CIRCUIT_OPEN", "suspended"));

        assertThatThrownBy(() -> service.assignProduitToStock(1L, 2L))
                .isInstanceOf(StockServiceUnavailableException.class);
        verify(produits, never()).save(any());
    }

    @Test
    void newProductGetsCreationDate() {
        Produit p = new Produit();
        assertThat(service.addProduit(p, null).getDateCreation()).isNotNull();
    }

    @Test
    void unknownProductOrCategoryAreReported() {
        when(produits.findById(9L)).thenReturn(Optional.empty());
        when(categories.findById(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.retrieveProduit(9L)).isInstanceOf(ProduitNotFoundException.class);
        assertThatThrownBy(() -> service.addProduit(new Produit(), 8L))
                .isInstanceOf(CategorieProduitNotFoundException.class);
    }
}

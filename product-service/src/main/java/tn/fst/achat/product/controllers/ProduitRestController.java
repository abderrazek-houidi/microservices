package tn.fst.achat.product.controllers;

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

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.fst.achat.product.dto.ProduitRequest;
import tn.fst.achat.product.dto.ProduitResponse;
import tn.fst.achat.product.entities.Produit;
import tn.fst.achat.product.resilience.StockLookup;
import tn.fst.achat.product.services.IProduitService;
import tn.fst.achat.product.services.StockIntegrationService;

@RestController
@RequestMapping("/produits")
@Tag(name = "Produits", description = "Product catalogue")
public class ProduitRestController {

    private static final StockLookup NOT_ASSIGNED = new StockLookup(null, "NOT_ASSIGNED", null, null);

    private final IProduitService produitService;
    private final StockIntegrationService stockIntegrationService;

    public ProduitRestController(IProduitService produitService, StockIntegrationService stockIntegrationService) {
        this.produitService = produitService;
        this.stockIntegrationService = stockIntegrationService;
    }

    @GetMapping
    @Operation(summary = "List products with optional search and filters")
    public List<ProduitResponse> getProduits(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categorieId,
            @RequestParam(required = false) Float minPrix,
            @RequestParam(required = false) Float maxPrix) {
        return produitService.searchProduits(search, categorieId, minPrix, maxPrix).stream()
                .map(p -> toResponse(p, p.getStockId() == null ? NOT_ASSIGNED : null))
                .toList();
    }

    @GetMapping("/batch")
    @Operation(summary = "Several products by id (internal use by facture-service, no stock lookup)")
    public List<ProduitResponse> getProduitsByIds(@RequestParam List<Long> ids) {
        return produitService.retrieveProduits(ids).stream().map(p -> toResponse(p, null)).toList();
    }

    @GetMapping("/{produitId}")
    @RateLimiter(name = "productApi")
    @Operation(summary = "Get a product with its stock (fetched from stock-service, protected by Resilience4j)")
    public ProduitResponse retrieveProduit(@PathVariable Long produitId) {
        Produit produit = produitService.retrieveProduit(produitId);
        if (produit.getStockId() == null) {
            return toResponse(produit, NOT_ASSIGNED);
        }
        return toResponse(produit, stockIntegrationService.lookupStock(produit.getStockId()));
    }

    @PostMapping
    @Operation(summary = "Create a product")
    public ResponseEntity<ProduitResponse> addProduit(@Valid @RequestBody ProduitRequest request) {
        Produit created = produitService.addProduit(toEntity(request), request.categorieProduitId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(created, null));
    }

    @PutMapping("/{produitId}")
    @Operation(summary = "Update a product")
    public ProduitResponse modifyProduit(@PathVariable Long produitId, @Valid @RequestBody ProduitRequest request) {
        Produit produit = toEntity(request);
        produit.setIdProduit(produitId);
        return toResponse(produitService.updateProduit(produit, request.categorieProduitId()), null);
    }

    @DeleteMapping("/{produitId}")
    @Operation(summary = "Delete a product")
    public ResponseEntity<Void> removeProduit(@PathVariable Long produitId) {
        produitService.deleteProduit(produitId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{produitId}/stock/{stockId}")
    @Operation(summary = "Assign a product to a stock (the stock is checked in stock-service)")
    public ProduitResponse assignProduitToStock(@PathVariable Long produitId, @PathVariable Long stockId) {
        return toResponse(produitService.assignProduitToStock(produitId, stockId), null);
    }

    @PutMapping("/{produitId}/categorie/{categorieProduitId}")
    @Operation(summary = "Assign a product to a category")
    public ProduitResponse assignProduitToCategorie(@PathVariable Long produitId,
                                                    @PathVariable Long categorieProduitId) {
        return toResponse(produitService.assignProduitToCategorie(produitId, categorieProduitId), null);
    }

    private static Produit toEntity(ProduitRequest request) {
        Produit produit = new Produit();
        produit.setCodeProduit(request.codeProduit());
        produit.setLibelleProduit(request.libelleProduit());
        produit.setPrix(request.prix());
        produit.setDateCreation(request.dateCreation());
        produit.setDateDerniereModification(request.dateDerniereModification());
        return produit;
    }

    static ProduitResponse toResponse(Produit p, StockLookup lookup) {
        return new ProduitResponse(
                p.getIdProduit(), p.getCodeProduit(), p.getLibelleProduit(), p.getPrix(),
                p.getDateCreation(), p.getDateDerniereModification(), p.getStockId(),
                p.getCategorieProduit() == null ? null : p.getCategorieProduit().getIdCategorieProduit(),
                p.getCategorieProduit() == null ? null : p.getCategorieProduit().getLibelleCategorie(),
                lookup == null ? null : lookup.stock(),
                lookup == null ? null : lookup.status(),
                lookup == null ? null : lookup.message());
    }
}

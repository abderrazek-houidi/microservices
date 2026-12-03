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
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.fst.achat.product.dto.CategorieProduitRequest;
import tn.fst.achat.product.dto.CategorieProduitResponse;
import tn.fst.achat.product.entities.CategorieProduit;
import tn.fst.achat.product.services.ICategorieProduitService;

@RestController
@RequestMapping("/categories-produits")
@Tag(name = "Categories produits", description = "Product categories")
public class CategorieProduitController {

    private final ICategorieProduitService categorieProduitService;

    public CategorieProduitController(ICategorieProduitService categorieProduitService) {
        this.categorieProduitService = categorieProduitService;
    }

    @GetMapping
    @Operation(summary = "List categories")
    public List<CategorieProduitResponse> getCategorieProduits() {
        return categorieProduitService.retrieveAllCategorieProduits().stream()
                .map(CategorieProduitController::toResponse).toList();
    }

    @GetMapping("/{categorieProduitId}")
    @Operation(summary = "Get a category")
    public CategorieProduitResponse retrieveCategorieProduit(@PathVariable Long categorieProduitId) {
        return toResponse(categorieProduitService.retrieveCategorieProduit(categorieProduitId));
    }

    @PostMapping
    @Operation(summary = "Create a category")
    public ResponseEntity<CategorieProduitResponse> addCategorieProduit(
            @Valid @RequestBody CategorieProduitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(categorieProduitService.addCategorieProduit(toEntity(request))));
    }

    @PutMapping("/{categorieProduitId}")
    @Operation(summary = "Update a category")
    public CategorieProduitResponse modifyCategorieProduit(@PathVariable Long categorieProduitId,
                                                           @Valid @RequestBody CategorieProduitRequest request) {
        CategorieProduit categorie = toEntity(request);
        categorie.setIdCategorieProduit(categorieProduitId);
        return toResponse(categorieProduitService.updateCategorieProduit(categorie));
    }

    @DeleteMapping("/{categorieProduitId}")
    @Operation(summary = "Delete a category")
    public ResponseEntity<Void> removeCategorieProduit(@PathVariable Long categorieProduitId) {
        categorieProduitService.deleteCategorieProduit(categorieProduitId);
        return ResponseEntity.noContent().build();
    }

    private static CategorieProduit toEntity(CategorieProduitRequest request) {
        CategorieProduit categorie = new CategorieProduit();
        categorie.setCodeCategorie(request.codeCategorie());
        categorie.setLibelleCategorie(request.libelleCategorie());
        return categorie;
    }

    private static CategorieProduitResponse toResponse(CategorieProduit c) {
        return new CategorieProduitResponse(c.getIdCategorieProduit(), c.getCodeCategorie(), c.getLibelleCategorie());
    }
}

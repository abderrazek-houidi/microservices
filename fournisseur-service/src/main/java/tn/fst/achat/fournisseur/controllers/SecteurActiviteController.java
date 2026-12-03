package tn.fst.achat.fournisseur.controllers;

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
import tn.fst.achat.fournisseur.dto.SecteurActiviteRequest;
import tn.fst.achat.fournisseur.dto.SecteurActiviteResponse;
import tn.fst.achat.fournisseur.entities.SecteurActivite;
import tn.fst.achat.fournisseur.services.SecteurActiviteService;

@RestController
@RequestMapping("/secteurs-activite")
@Tag(name = "Secteurs activite", description = "Business sectors")
public class SecteurActiviteController {

    private final SecteurActiviteService service;

    public SecteurActiviteController(SecteurActiviteService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List business sectors")
    public List<SecteurActiviteResponse> getAll() {
        return service.retrieveAll().stream().map(SecteurActiviteController::toResponse).toList();
    }

    @GetMapping("/{secteurActiviteId}")
    @Operation(summary = "Get a business sector")
    public SecteurActiviteResponse get(@PathVariable Long secteurActiviteId) {
        return toResponse(service.retrieve(secteurActiviteId));
    }

    @PostMapping
    @Operation(summary = "Create a business sector")
    public ResponseEntity<SecteurActiviteResponse> add(@Valid @RequestBody SecteurActiviteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(service.add(toEntity(request))));
    }

    @PutMapping("/{secteurActiviteId}")
    @Operation(summary = "Update a business sector")
    public SecteurActiviteResponse update(@PathVariable Long secteurActiviteId,
                                          @Valid @RequestBody SecteurActiviteRequest request) {
        SecteurActivite secteur = toEntity(request);
        secteur.setIdSecteurActivite(secteurActiviteId);
        return toResponse(service.update(secteur));
    }

    @DeleteMapping("/{secteurActiviteId}")
    @Operation(summary = "Delete a business sector")
    public ResponseEntity<Void> delete(@PathVariable Long secteurActiviteId) {
        service.delete(secteurActiviteId);
        return ResponseEntity.noContent().build();
    }

    private static SecteurActivite toEntity(SecteurActiviteRequest request) {
        SecteurActivite secteur = new SecteurActivite();
        secteur.setCodeSecteurActivite(request.codeSecteurActivite());
        secteur.setLibelleSecteurActivite(request.libelleSecteurActivite());
        return secteur;
    }

    private static SecteurActiviteResponse toResponse(SecteurActivite s) {
        return new SecteurActiviteResponse(s.getIdSecteurActivite(), s.getCodeSecteurActivite(),
                s.getLibelleSecteurActivite());
    }
}

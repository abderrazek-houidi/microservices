package tn.fst.achat.fournisseur.controllers;

import java.util.List;
import java.util.stream.Collectors;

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
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import tn.fst.achat.fournisseur.dto.DetailFournisseurRequest;
import tn.fst.achat.fournisseur.dto.DetailFournisseurResponse;
import tn.fst.achat.fournisseur.dto.FournisseurRequest;
import tn.fst.achat.fournisseur.dto.FournisseurResponse;
import tn.fst.achat.fournisseur.entities.CategorieFournisseur;
import tn.fst.achat.fournisseur.entities.DetailFournisseur;
import tn.fst.achat.fournisseur.entities.Fournisseur;
import tn.fst.achat.fournisseur.entities.SecteurActivite;
import tn.fst.achat.fournisseur.services.FournisseurService;

@RestController
@RequestMapping("/fournisseurs")
@Tag(name = "Fournisseurs", description = "Suppliers")
public class FournisseurRestController {

    private final FournisseurService fournisseurService;

    public FournisseurRestController(FournisseurService fournisseurService) {
        this.fournisseurService = fournisseurService;
    }

    @GetMapping
    @Operation(summary = "List suppliers with optional search (code / label) and category filter")
    public List<FournisseurResponse> getFournisseurs(@RequestParam(required = false) String search,
                                                     @RequestParam(required = false) CategorieFournisseur categorie) {
        return fournisseurService.search(search, categorie).stream().map(FournisseurRestController::toResponse).toList();
    }

    @GetMapping("/{fournisseurId}")
    @Operation(summary = "Get a supplier")
    public FournisseurResponse retrieveFournisseur(@PathVariable Long fournisseurId) {
        return toResponse(fournisseurService.retrieve(fournisseurId));
    }

    @PostMapping
    @Operation(summary = "Create a supplier (details required)")
    public ResponseEntity<FournisseurResponse> addFournisseur(@Valid @RequestBody FournisseurRequest request) {
        if (request.detailFournisseur() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "detailFournisseur is required on creation");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(fournisseurService.add(toEntity(request))));
    }

    @PutMapping("/{fournisseurId}")
    @Operation(summary = "Update a supplier (omit details to keep the existing ones)")
    public FournisseurResponse modifyFournisseur(@PathVariable Long fournisseurId,
                                                 @Valid @RequestBody FournisseurRequest request) {
        Fournisseur fournisseur = toEntity(request);
        fournisseur.setIdFournisseur(fournisseurId);
        return toResponse(fournisseurService.update(fournisseur));
    }

    @DeleteMapping("/{fournisseurId}")
    @Operation(summary = "Delete a supplier")
    public ResponseEntity<Void> removeFournisseur(@PathVariable Long fournisseurId) {
        fournisseurService.delete(fournisseurId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{fournisseurId}/secteurs-activite/{secteurActiviteId}")
    @Operation(summary = "Assign a business sector to a supplier")
    public FournisseurResponse assignSecteurActivite(@PathVariable Long fournisseurId,
                                                     @PathVariable Long secteurActiviteId) {
        return toResponse(fournisseurService.assignSecteurActivite(fournisseurId, secteurActiviteId));
    }

    private static Fournisseur toEntity(FournisseurRequest request) {
        Fournisseur fournisseur = new Fournisseur();
        fournisseur.setCode(request.code());
        fournisseur.setLibelle(request.libelle());
        fournisseur.setCategorieFournisseur(request.categorieFournisseur());
        DetailFournisseurRequest d = request.detailFournisseur();
        if (d != null) {
            DetailFournisseur detail = new DetailFournisseur();
            detail.setEmail(d.email());
            detail.setDateDebutCollaboration(d.dateDebutCollaboration());
            detail.setAdresse(d.adresse());
            detail.setMatricule(d.matricule());
            fournisseur.setDetailFournisseur(detail);
        }
        return fournisseur;
    }

    static FournisseurResponse toResponse(Fournisseur f) {
        DetailFournisseur d = f.getDetailFournisseur();
        return new FournisseurResponse(
                f.getIdFournisseur(), f.getCode(), f.getLibelle(), f.getCategorieFournisseur(),
                d == null ? null : d.getIdDetailFournisseur(),
                f.getSecteurActivites().stream().map(SecteurActivite::getIdSecteurActivite).collect(Collectors.toSet()),
                d == null ? null : new DetailFournisseurResponse(d.getIdDetailFournisseur(), d.getEmail(),
                        d.getDateDebutCollaboration(), d.getAdresse(), d.getMatricule()));
    }
}

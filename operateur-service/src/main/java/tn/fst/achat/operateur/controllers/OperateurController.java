package tn.fst.achat.operateur.controllers;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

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
import tn.fst.achat.operateur.dto.OperateurRequest;
import tn.fst.achat.operateur.dto.OperateurResponse;
import tn.fst.achat.operateur.entities.Operateur;
import tn.fst.achat.operateur.services.OperateurService;

@RestController
@RequestMapping("/operateurs")
@Tag(name = "Operateurs", description = "Operators")
public class OperateurController {

    private final OperateurService service;

    public OperateurController(OperateurService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List operators, optionally searched by name")
    public List<OperateurResponse> getOperateurs(@RequestParam(required = false) String search) {
        return service.search(search).stream().map(OperateurController::toResponse).toList();
    }

    @GetMapping("/{operateurId}")
    @Operation(summary = "Get an operator")
    public OperateurResponse retrieveOperateur(@PathVariable Long operateurId) {
        return toResponse(service.retrieve(operateurId));
    }

    @PostMapping
    @Operation(summary = "Create an operator (password stored as a BCrypt hash)")
    public ResponseEntity<OperateurResponse> addOperateur(@Valid @RequestBody OperateurRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(service.add(toEntity(request))));
    }

    @PutMapping("/{operateurId}")
    @Operation(summary = "Update an operator")
    public OperateurResponse modifyOperateur(@PathVariable Long operateurId,
                                             @Valid @RequestBody OperateurRequest request) {
        Operateur operateur = toEntity(request);
        operateur.setIdOperateur(operateurId);
        return toResponse(service.update(operateur));
    }

    @DeleteMapping("/{operateurId}")
    @Operation(summary = "Delete an operator")
    public ResponseEntity<Void> removeOperateur(@PathVariable Long operateurId) {
        service.delete(operateurId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Assign an invoice to an operator (checked in facture-service). The gateway also routes the
     * legacy path {@code /api/facture/assignOperateurToFacture/{op}/{facture}} here.
     */
    @PutMapping("/{operateurId}/factures/{factureId}")
    @Operation(summary = "Assign an invoice to an operator")
    public OperateurResponse assignFacture(@PathVariable Long operateurId, @PathVariable Long factureId) {
        return toResponse(service.assignFacture(operateurId, factureId));
    }

    @DeleteMapping("/{operateurId}/factures/{factureId}")
    @Operation(summary = "Remove an invoice from an operator")
    public OperateurResponse unassignFacture(@PathVariable Long operateurId, @PathVariable Long factureId) {
        return toResponse(service.unassignFacture(operateurId, factureId));
    }

    private static Operateur toEntity(OperateurRequest request) {
        Operateur operateur = new Operateur();
        operateur.setNom(request.nom());
        operateur.setPrenom(request.prenom());
        operateur.setPassword(request.password());
        return operateur;
    }

    private static OperateurResponse toResponse(Operateur o) {
        Set<Long> factures = new TreeSet<>(o.getFactureIds());
        return new OperateurResponse(o.getIdOperateur(), o.getNom(), o.getPrenom(), factures);
    }
}

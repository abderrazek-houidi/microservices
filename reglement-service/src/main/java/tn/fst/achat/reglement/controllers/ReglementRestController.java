package tn.fst.achat.reglement.controllers;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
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
import tn.fst.achat.reglement.dto.RecouvrementResponse;
import tn.fst.achat.reglement.dto.ReglementRequest;
import tn.fst.achat.reglement.dto.ReglementResponse;
import tn.fst.achat.reglement.entities.Reglement;
import tn.fst.achat.reglement.services.ReglementService;

@RestController
@RequestMapping("/reglements")
@Tag(name = "Reglements", description = "Invoice payments")
public class ReglementRestController {

    private final ReglementService service;

    public ReglementRestController(ReglementService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List payments, optionally filtered by status (payee) and invoice")
    public List<ReglementResponse> getReglements(@RequestParam(required = false) Boolean payee,
                                                 @RequestParam(required = false) Long factureId) {
        return service.search(payee, factureId).stream().map(ReglementRestController::toResponse).toList();
    }

    @GetMapping("/{reglementId}")
    @Operation(summary = "Get a payment")
    public ReglementResponse retrieveReglement(@PathVariable Long reglementId) {
        return toResponse(service.retrieve(reglementId));
    }

    @PostMapping
    @Operation(summary = "Record a payment (invoice checked in facture-service, remaining amount computed)")
    public ResponseEntity<ReglementResponse> addReglement(@Valid @RequestBody ReglementRequest request) {
        if (request.factureId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "factureId is required");
        }
        Reglement reglement = toEntity(request);
        reglement.setFactureId(request.factureId());
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(service.add(reglement)));
    }

    @PutMapping("/{reglementId}")
    @Operation(summary = "Update a payment")
    public ReglementResponse updateReglement(@PathVariable Long reglementId,
                                             @Valid @RequestBody ReglementRequest request) {
        Reglement reglement = toEntity(request);
        reglement.setIdReglement(reglementId);
        return toResponse(service.update(reglement));
    }

    @DeleteMapping("/{reglementId}")
    @Operation(summary = "Delete a payment")
    public ResponseEntity<Void> deleteReglement(@PathVariable Long reglementId) {
        service.delete(reglementId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/facture/{factureId}")
    @Operation(summary = "Payments of an invoice")
    public List<ReglementResponse> findByFacture(@PathVariable Long factureId) {
        return service.byFacture(factureId).stream().map(ReglementRestController::toResponse).toList();
    }

    @GetMapping("/revenue")
    @Operation(summary = "Total paid between two dates")
    public double getRevenueBetweenDates(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return service.revenue(startDate, endDate);
    }

    @GetMapping("/recouvrement/{startDate}/{endDate}")
    @Operation(summary = "Recovery rate between two dates (invoices total fetched from facture-service)")
    public RecouvrementResponse recouvrement(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return service.recouvrement(startDate, endDate);
    }

    /**
     * Legacy path of the monolith ({@code /facture/pourcentageRecouvrement/...}), routed here by the
     * gateway: returns only the percentage, as the frontend expects.
     */
    @GetMapping("/recouvrement/{startDate}/{endDate}/pourcentage")
    @Operation(summary = "Recovery rate only (legacy frontend endpoint)")
    public double pourcentage(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return service.recouvrement(startDate, endDate).pourcentageRecouvrement();
    }

    private static Reglement toEntity(ReglementRequest request) {
        Reglement reglement = new Reglement();
        reglement.setMontantPaye(request.montantPaye());
        reglement.setMontantRestant(request.montantRestant());
        reglement.setPayee(request.payee() != null && request.payee());
        reglement.setDateReglement(request.dateReglement());
        return reglement;
    }

    private static ReglementResponse toResponse(Reglement r) {
        return new ReglementResponse(r.getIdReglement(), r.getMontantPaye(), r.getMontantRestant(), r.getPayee(),
                r.getDateReglement(), r.getFactureId());
    }
}

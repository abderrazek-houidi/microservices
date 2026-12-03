package tn.fst.achat.facture.controllers;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
import tn.fst.achat.facture.dto.FactureRequest;
import tn.fst.achat.facture.dto.FactureResponse;
import tn.fst.achat.facture.entities.DetailFacture;
import tn.fst.achat.facture.entities.Facture;
import tn.fst.achat.facture.services.FactureService;
import tn.fst.achat.facture.services.FournisseurLookup;
import tn.fst.achat.facture.services.RemoteServices;

/** Paths kept identical to the original application so the frontend works unchanged. */
@RestController
@RequestMapping("/facture")
@Tag(name = "Factures", description = "Invoice management")
public class FactureRestController {

    private final FactureService factureService;
    private final RemoteServices remote;

    public FactureRestController(FactureService factureService, RemoteServices remote) {
        this.factureService = factureService;
        this.remote = remote;
    }

    @GetMapping("/retrieve-all-factures")
    @Operation(summary = "List invoices with optional filters (archived, supplier, creation date range)")
    public List<FactureResponse> getFactures(
            @RequestParam(required = false) Boolean archivee,
            @RequestParam(required = false) Long fournisseurId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return factureService.search(archivee, fournisseurId, dateFrom, dateTo).stream()
                .map(f -> toResponse(f, null)).toList();
    }

    @GetMapping("/retrieve-facture/{facture-id}")
    @Operation(summary = "Get an invoice with its supplier (fetched from fournisseur-service)")
    public FactureResponse retrieveFacture(@PathVariable("facture-id") Long factureId) {
        Facture facture = factureService.retrieve(factureId);
        FournisseurLookup lookup = facture.getFournisseurId() == null
                ? null : remote.lookupFournisseur(facture.getFournisseurId());
        return toResponse(facture, lookup);
    }

    @PostMapping("/add-facture")
    @Operation(summary = "Create an invoice; lines are priced with product-service")
    public ResponseEntity<FactureResponse> addFacture(@Valid @RequestBody FactureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(factureService.add(request), null));
    }

    @PutMapping("/cancel-facture/{facture-id}")
    @Operation(summary = "Cancel (archive) an invoice")
    public ResponseEntity<Void> cancelFacture(@PathVariable("facture-id") Long factureId) {
        factureService.cancel(factureId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/getFactureByFournisseur/{fournisseur-id}")
    @Operation(summary = "Invoices of a supplier (the supplier is checked in fournisseur-service)")
    public List<FactureResponse> getFactureByFournisseur(@PathVariable("fournisseur-id") Long fournisseurId) {
        // 404 if the supplier does not exist; if fournisseur-service is down, local data is still returned.
        FournisseurLookup lookup = remote.lookupFournisseur(fournisseurId);
        return factureService.byFournisseur(fournisseurId).stream().map(f -> toResponse(f, lookup)).toList();
    }

    @GetMapping("/total")
    @Operation(summary = "Total amount of non-archived invoices created between two dates (used by reglement-service)")
    public double total(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return factureService.totalBetween(startDate, endDate);
    }

    static FactureResponse toResponse(Facture f, FournisseurLookup lookup) {
        List<FactureResponse.Line> lines = f.getDetailsFacture().stream().map(FactureRestController::toLine).toList();
        return new FactureResponse(f.getIdFacture(), f.getMontantRemise(), f.getMontantFacture(),
                f.getDateCreationFacture(), f.getDateDerniereModificationFacture(), f.getArchivee(), lines,
                f.getFournisseurId(),
                lookup == null ? null : lookup.fournisseur(),
                lookup == null ? null : lookup.status(),
                lookup == null ? null : lookup.message());
    }

    private static FactureResponse.Line toLine(DetailFacture d) {
        return new FactureResponse.Line(d.getIdDetailFacture(), d.getQteCommandee(), d.getPrixTotalDetail(),
                d.getPourcentageRemise(), d.getMontantRemise(),
                new FactureResponse.Product(d.getProduitId(), d.getCodeProduit(), d.getLibelleProduit(),
                        d.getPrixUnitaire()));
    }
}

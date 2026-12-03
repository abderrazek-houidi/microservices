package tn.fst.achat.facture.services;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.facture.clients.ProduitDto;
import tn.fst.achat.facture.dto.DetailFactureRequest;
import tn.fst.achat.facture.dto.FactureRequest;
import tn.fst.achat.facture.entities.DetailFacture;
import tn.fst.achat.facture.entities.Facture;
import tn.fst.achat.facture.exceptions.DependencyUnavailableException;
import tn.fst.achat.facture.exceptions.FactureNotFoundException;
import tn.fst.achat.facture.repositories.FactureRepository;

@Service
@Slf4j
public class FactureService {

    private final FactureRepository factureRepository;
    private final RemoteServices remote;

    public FactureService(FactureRepository factureRepository, RemoteServices remote) {
        this.factureRepository = factureRepository;
        this.remote = remote;
    }

    @Transactional(readOnly = true)
    public List<Facture> search(Boolean archivee, Long fournisseurId, LocalDate dateFrom, LocalDate dateTo) {
        return factureRepository.search(archivee, fournisseurId, dateFrom, dateTo);
    }

    @Transactional(readOnly = true)
    public Facture retrieve(Long id) {
        return factureRepository.findById(id).orElseThrow(() -> new FactureNotFoundException(id));
    }

    /** Creates an invoice; lines are priced with product-service and the supplier checked in fournisseur-service. */
    @Transactional
    public Facture add(FactureRequest request) {
        Facture facture = new Facture();
        facture.setDateCreationFacture(request.dateCreationFacture() == null
                ? LocalDate.now() : request.dateCreationFacture());
        facture.setDateDerniereModificationFacture(request.dateDerniereModificationFacture());
        facture.setArchivee(request.archivee() != null && request.archivee());
        facture.setMontantFacture(request.montantFacture());
        facture.setMontantRemise(request.montantRemise());

        if (request.fournisseurId() != null) {
            FournisseurLookup lookup = remote.lookupFournisseur(request.fournisseurId());
            if (!lookup.isAvailable()) {
                throw new DependencyUnavailableException(lookup.message() + ": the supplier cannot be verified");
            }
            facture.setFournisseurId(request.fournisseurId());
        }

        List<DetailFactureRequest> lines = request.detailsFacture();
        if (lines != null && !lines.isEmpty()) {
            Map<Long, ProduitDto> produits = remote.getProduits(
                    lines.stream().map(DetailFactureRequest::produitId).collect(Collectors.toSet()));
            addLines(facture, lines, produits);
        }
        Facture saved = factureRepository.save(facture);
        log.info("Facture {} created: {} lines, total {}", saved.getIdFacture(),
                saved.getDetailsFacture().size(), saved.getMontantFacture());
        return saved;
    }

    /** Same computation as the original monolith (addDetailsFacture). */
    private static void addLines(Facture facture, List<DetailFactureRequest> lines, Map<Long, ProduitDto> produits) {
        float montantFacture = 0;
        float montantRemise = 0;
        for (DetailFactureRequest line : lines) {
            ProduitDto produit = produits.get(line.produitId());
            int remise = line.pourcentageRemise() == null ? 0 : line.pourcentageRemise();
            float prixTotal = line.qteCommandee() * produit.prix();
            float montantRemiseLigne = prixTotal * remise / 100;

            DetailFacture detail = new DetailFacture();
            detail.setProduitId(produit.idProduit());
            detail.setCodeProduit(produit.codeProduit());
            detail.setLibelleProduit(produit.libelleProduit());
            detail.setPrixUnitaire(produit.prix());
            detail.setQteCommandee(line.qteCommandee());
            detail.setPourcentageRemise(remise);
            detail.setMontantRemise(montantRemiseLigne);
            detail.setPrixTotalDetail(prixTotal - montantRemiseLigne);
            detail.setFacture(facture);
            facture.getDetailsFacture().add(detail);

            montantFacture += prixTotal - montantRemiseLigne;
            montantRemise += montantRemiseLigne;
        }
        facture.setMontantFacture(montantFacture);
        facture.setMontantRemise(montantRemise);
    }

    @Transactional
    public void cancel(Long id) {
        Facture facture = retrieve(id);
        facture.setArchivee(true);
        facture.setDateDerniereModificationFacture(LocalDate.now());
        factureRepository.save(facture);
        log.info("Facture {} cancelled (archived)", id);
    }

    @Transactional(readOnly = true)
    public List<Facture> byFournisseur(Long fournisseurId) {
        return factureRepository.findByFournisseurIdOrderByIdFacture(fournisseurId);
    }

    @Transactional(readOnly = true)
    public double totalBetween(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before or equal to end date");
        }
        // Amounts are stored as FLOAT: round to cents to avoid values like 406.29998779.
        return Math.round(factureRepository.totalBetween(startDate, endDate) * 100) / 100.0;
    }
}

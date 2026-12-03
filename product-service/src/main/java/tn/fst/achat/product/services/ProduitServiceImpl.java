package tn.fst.achat.product.services;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.entities.CategorieProduit;
import tn.fst.achat.product.entities.Produit;
import tn.fst.achat.product.exceptions.CategorieProduitNotFoundException;
import tn.fst.achat.product.exceptions.ProduitNotFoundException;
import tn.fst.achat.product.exceptions.StockServiceUnavailableException;
import tn.fst.achat.product.repositories.CategorieProduitRepository;
import tn.fst.achat.product.repositories.ProduitRepository;
import tn.fst.achat.product.resilience.StockLookup;

@Service
@Slf4j
public class ProduitServiceImpl implements IProduitService {

    private final ProduitRepository produitRepository;
    private final CategorieProduitRepository categorieProduitRepository;
    private final StockIntegrationService stockIntegrationService;

    public ProduitServiceImpl(ProduitRepository produitRepository,
                              CategorieProduitRepository categorieProduitRepository,
                              StockIntegrationService stockIntegrationService) {
        this.produitRepository = produitRepository;
        this.categorieProduitRepository = categorieProduitRepository;
        this.stockIntegrationService = stockIntegrationService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Produit> searchProduits(String search, Long categorieId, Float minPrix, Float maxPrix) {
        String term = (search == null || search.isBlank()) ? null : search.trim();
        List<Produit> produits = produitRepository.search(term, categorieId, minPrix, maxPrix);
        log.info("Retrieved {} products", produits.size());
        return produits;
    }

    @Override
    @Transactional(readOnly = true)
    public Produit retrieveProduit(Long produitId) {
        return produitRepository.findById(produitId)
                .orElseThrow(() -> new ProduitNotFoundException(produitId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Produit> retrieveProduits(Collection<Long> ids) {
        return produitRepository.findByIdProduitIn(ids);
    }

    @Override
    @Transactional
    public Produit addProduit(Produit produit, Long categorieProduitId) {
        if (produit.getDateCreation() == null) {
            produit.setDateCreation(LocalDate.now());
        }
        produit.setCategorieProduit(findCategorie(categorieProduitId));
        Produit saved = produitRepository.save(produit);
        log.info("Product '{}' added with id {}", saved.getLibelleProduit(), saved.getIdProduit());
        return saved;
    }

    @Override
    @Transactional
    public Produit updateProduit(Produit produit, Long categorieProduitId) {
        Produit existing = retrieveProduit(produit.getIdProduit());
        existing.setCodeProduit(produit.getCodeProduit());
        existing.setLibelleProduit(produit.getLibelleProduit());
        existing.setPrix(produit.getPrix());
        existing.setDateDerniereModification(LocalDate.now());
        if (categorieProduitId != null) {
            existing.setCategorieProduit(findCategorie(categorieProduitId));
        }
        log.info("Updated product {}", existing.getIdProduit());
        return produitRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteProduit(Long produitId) {
        if (!produitRepository.existsById(produitId)) {
            throw new ProduitNotFoundException(produitId);
        }
        produitRepository.deleteById(produitId);
        log.info("Deleted product {}", produitId);
    }

    @Override
    @Transactional
    public Produit assignProduitToStock(Long produitId, Long stockId) {
        Produit produit = retrieveProduit(produitId);
        // The stock belongs to stock-service: check it exists there before linking it.
        StockLookup lookup = stockIntegrationService.lookupStock(stockId);
        if (!lookup.isAvailable()) {
            throw new StockServiceUnavailableException(
                    "Cannot assign the stock right now: " + lookup.message() + ". Please retry later.");
        }
        produit.setStockId(stockId);
        log.info("Assigned product {} to stock {}", produitId, stockId);
        return produitRepository.save(produit);
    }

    @Override
    @Transactional
    public Produit assignProduitToCategorie(Long produitId, Long categorieProduitId) {
        Produit produit = retrieveProduit(produitId);
        produit.setCategorieProduit(findCategorie(categorieProduitId));
        return produitRepository.save(produit);
    }

    private CategorieProduit findCategorie(Long categorieProduitId) {
        if (categorieProduitId == null) {
            return null;
        }
        return categorieProduitRepository.findById(categorieProduitId)
                .orElseThrow(() -> new CategorieProduitNotFoundException(categorieProduitId));
    }
}

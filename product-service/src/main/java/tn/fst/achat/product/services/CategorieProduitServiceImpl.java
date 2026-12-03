package tn.fst.achat.product.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.achat.product.entities.CategorieProduit;
import tn.fst.achat.product.exceptions.CategorieProduitNotFoundException;
import tn.fst.achat.product.repositories.CategorieProduitRepository;

@Service
public class CategorieProduitServiceImpl implements ICategorieProduitService {

    private final CategorieProduitRepository categorieProduitRepository;

    public CategorieProduitServiceImpl(CategorieProduitRepository categorieProduitRepository) {
        this.categorieProduitRepository = categorieProduitRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategorieProduit> retrieveAllCategorieProduits() {
        return categorieProduitRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public CategorieProduit retrieveCategorieProduit(Long id) {
        return categorieProduitRepository.findById(id)
                .orElseThrow(() -> new CategorieProduitNotFoundException(id));
    }

    @Override
    @Transactional
    public CategorieProduit addCategorieProduit(CategorieProduit categorieProduit) {
        return categorieProduitRepository.save(categorieProduit);
    }

    @Override
    @Transactional
    public CategorieProduit updateCategorieProduit(CategorieProduit categorieProduit) {
        CategorieProduit existing = retrieveCategorieProduit(categorieProduit.getIdCategorieProduit());
        existing.setCodeCategorie(categorieProduit.getCodeCategorie());
        existing.setLibelleCategorie(categorieProduit.getLibelleCategorie());
        return categorieProduitRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteCategorieProduit(Long id) {
        if (!categorieProduitRepository.existsById(id)) {
            throw new CategorieProduitNotFoundException(id);
        }
        categorieProduitRepository.deleteById(id);
    }
}

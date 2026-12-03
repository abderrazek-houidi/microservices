package tn.fst.achat.fournisseur.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.fournisseur.entities.CategorieFournisseur;
import tn.fst.achat.fournisseur.entities.Fournisseur;
import tn.fst.achat.fournisseur.entities.SecteurActivite;
import tn.fst.achat.fournisseur.exceptions.FournisseurNotFoundException;
import tn.fst.achat.fournisseur.exceptions.SecteurActiviteNotFoundException;
import tn.fst.achat.fournisseur.repositories.FournisseurRepository;
import tn.fst.achat.fournisseur.repositories.SecteurActiviteRepository;

@Service
@Slf4j
public class FournisseurService {

    private final FournisseurRepository fournisseurRepository;
    private final SecteurActiviteRepository secteurActiviteRepository;

    public FournisseurService(FournisseurRepository fournisseurRepository,
                              SecteurActiviteRepository secteurActiviteRepository) {
        this.fournisseurRepository = fournisseurRepository;
        this.secteurActiviteRepository = secteurActiviteRepository;
    }

    @Transactional(readOnly = true)
    public List<Fournisseur> search(String search, CategorieFournisseur categorie) {
        String term = (search == null || search.isBlank()) ? null : search.trim();
        return fournisseurRepository.search(term, categorie);
    }

    @Transactional(readOnly = true)
    public Fournisseur retrieve(Long id) {
        return fournisseurRepository.findById(id).orElseThrow(() -> new FournisseurNotFoundException(id));
    }

    @Transactional
    public Fournisseur add(Fournisseur fournisseur) {
        Fournisseur saved = fournisseurRepository.save(fournisseur);
        log.info("Fournisseur '{}' added with id {}", saved.getLibelle(), saved.getIdFournisseur());
        return saved;
    }

    @Transactional
    public Fournisseur update(Fournisseur fournisseur) {
        Fournisseur existing = retrieve(fournisseur.getIdFournisseur());
        existing.setCode(fournisseur.getCode());
        existing.setLibelle(fournisseur.getLibelle());
        existing.setCategorieFournisseur(fournisseur.getCategorieFournisseur());
        if (fournisseur.getDetailFournisseur() != null) {
            existing.setDetailFournisseur(fournisseur.getDetailFournisseur());
        }
        return fournisseurRepository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!fournisseurRepository.existsById(id)) {
            throw new FournisseurNotFoundException(id);
        }
        fournisseurRepository.deleteById(id);
        log.info("Deleted fournisseur {}", id);
    }

    @Transactional
    public Fournisseur assignSecteurActivite(Long fournisseurId, Long secteurActiviteId) {
        Fournisseur fournisseur = retrieve(fournisseurId);
        SecteurActivite secteur = secteurActiviteRepository.findById(secteurActiviteId)
                .orElseThrow(() -> new SecteurActiviteNotFoundException(secteurActiviteId));
        fournisseur.getSecteurActivites().add(secteur);
        return fournisseurRepository.save(fournisseur);
    }
}

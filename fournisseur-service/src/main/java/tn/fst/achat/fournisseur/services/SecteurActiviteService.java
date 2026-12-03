package tn.fst.achat.fournisseur.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.achat.fournisseur.entities.SecteurActivite;
import tn.fst.achat.fournisseur.exceptions.SecteurActiviteNotFoundException;
import tn.fst.achat.fournisseur.repositories.SecteurActiviteRepository;

@Service
public class SecteurActiviteService {

    private final SecteurActiviteRepository repository;

    public SecteurActiviteService(SecteurActiviteRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<SecteurActivite> retrieveAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public SecteurActivite retrieve(Long id) {
        return repository.findById(id).orElseThrow(() -> new SecteurActiviteNotFoundException(id));
    }

    @Transactional
    public SecteurActivite add(SecteurActivite secteur) {
        return repository.save(secteur);
    }

    @Transactional
    public SecteurActivite update(SecteurActivite secteur) {
        SecteurActivite existing = retrieve(secteur.getIdSecteurActivite());
        existing.setCodeSecteurActivite(secteur.getCodeSecteurActivite());
        existing.setLibelleSecteurActivite(secteur.getLibelleSecteurActivite());
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new SecteurActiviteNotFoundException(id);
        }
        repository.deleteById(id);
    }
}

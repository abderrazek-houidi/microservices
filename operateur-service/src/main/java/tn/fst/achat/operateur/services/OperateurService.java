package tn.fst.achat.operateur.services;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.operateur.entities.Operateur;
import tn.fst.achat.operateur.exceptions.OperateurNotFoundException;
import tn.fst.achat.operateur.repositories.OperateurRepository;

@Service
@Slf4j
public class OperateurService {

    private final OperateurRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final RemoteServices remote;

    public OperateurService(OperateurRepository repository, PasswordEncoder passwordEncoder, RemoteServices remote) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.remote = remote;
    }

    @Transactional(readOnly = true)
    public List<Operateur> search(String search) {
        return repository.search(search == null || search.isBlank() ? null : search.trim());
    }

    @Transactional(readOnly = true)
    public Operateur retrieve(Long id) {
        return repository.findById(id).orElseThrow(() -> new OperateurNotFoundException(id));
    }

    @Transactional
    public Operateur add(Operateur operateur) {
        operateur.setPassword(passwordEncoder.encode(operateur.getPassword()));
        return repository.save(operateur);
    }

    @Transactional
    public Operateur update(Operateur operateur) {
        Operateur existing = retrieve(operateur.getIdOperateur());
        existing.setNom(operateur.getNom());
        existing.setPrenom(operateur.getPrenom());
        existing.setPassword(passwordEncoder.encode(operateur.getPassword()));
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new OperateurNotFoundException(id);
        }
        repository.deleteById(id);
    }

    /** The invoice is checked in facture-service; an invoice belongs to one operator at a time. */
    @Transactional
    public Operateur assignFacture(Long operateurId, Long factureId) {
        Operateur operateur = retrieve(operateurId);
        remote.getFacture(factureId);
        for (Operateur previous : repository.findByFacture(factureId)) {
            previous.getFactureIds().remove(factureId);
        }
        // Remove the previous link before inserting the new one (an invoice has a single operator).
        repository.flush();
        operateur.getFactureIds().add(factureId);
        log.info("Invoice {} assigned to operator {}", factureId, operateurId);
        return repository.save(operateur);
    }

    @Transactional
    public Operateur unassignFacture(Long operateurId, Long factureId) {
        Operateur operateur = retrieve(operateurId);
        operateur.getFactureIds().remove(factureId);
        return repository.save(operateur);
    }
}

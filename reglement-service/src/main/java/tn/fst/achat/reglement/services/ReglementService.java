package tn.fst.achat.reglement.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.reglement.clients.FactureDto;
import tn.fst.achat.reglement.dto.RecouvrementResponse;
import tn.fst.achat.reglement.entities.Reglement;
import tn.fst.achat.reglement.exceptions.InvalidPaymentException;
import tn.fst.achat.reglement.exceptions.ReglementNotFoundException;
import tn.fst.achat.reglement.repositories.ReglementRepository;

@Service
@Slf4j
public class ReglementService {

    private final ReglementRepository repository;
    private final RemoteServices remote;

    public ReglementService(ReglementRepository repository, RemoteServices remote) {
        this.repository = repository;
        this.remote = remote;
    }

    @Transactional(readOnly = true)
    public List<Reglement> search(Boolean payee, Long factureId) {
        return repository.search(payee, factureId);
    }

    @Transactional(readOnly = true)
    public Reglement retrieve(Long id) {
        return repository.findById(id).orElseThrow(() -> new ReglementNotFoundException(id));
    }

    /** Records a payment: the invoice is fetched from facture-service to compute what remains due. */
    @Transactional
    public Reglement add(Reglement reglement) {
        FactureDto facture = remote.getFacture(reglement.getFactureId());
        if (Boolean.TRUE.equals(facture.archivee())) {
            throw new InvalidPaymentException("Invoice " + facture.idFacture() + " is cancelled (archived)");
        }
        double alreadyPaid = repository.totalPaidForFacture(facture.idFacture());
        double due = round(facture.montantFacture() - alreadyPaid);
        if (reglement.getMontantPaye() > due + 0.001) {
            throw new InvalidPaymentException("Payment of " + reglement.getMontantPaye()
                    + " exceeds the amount still due (" + due + ") on invoice " + facture.idFacture());
        }
        float restant = (float) round(due - reglement.getMontantPaye());
        reglement.setMontantRestant(restant);
        reglement.setPayee(restant <= 0.001f);
        Reglement saved = repository.save(reglement);
        log.info("Payment {} on invoice {}: paid {}, remaining {}", saved.getIdReglement(),
                facture.idFacture(), saved.getMontantPaye(), saved.getMontantRestant());
        return saved;
    }

    @Transactional
    public Reglement update(Reglement reglement) {
        Reglement existing = retrieve(reglement.getIdReglement());
        existing.setMontantPaye(reglement.getMontantPaye());
        existing.setMontantRestant(reglement.getMontantRestant());
        existing.setPayee(reglement.getPayee());
        existing.setDateReglement(reglement.getDateReglement());
        return repository.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ReglementNotFoundException(id);
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Reglement> byFacture(Long factureId) {
        return repository.findByFactureIdOrderByIdReglement(factureId);
    }

    @Transactional(readOnly = true)
    public double revenue(LocalDate startDate, LocalDate endDate) {
        checkRange(startDate, endDate);
        return round(repository.revenueBetween(startDate, endDate));
    }

    /** Recovery rate = payments / invoiced amount over the period (invoices come from facture-service). */
    @Transactional(readOnly = true)
    public RecouvrementResponse recouvrement(LocalDate startDate, LocalDate endDate) {
        double regle = revenue(startDate, endDate);
        double factures = round(remote.getTotalFactures(startDate, endDate));
        double pourcentage = factures == 0 ? 0 : round(regle / factures * 100);
        return new RecouvrementResponse(startDate, endDate, factures, regle, pourcentage);
    }

    private static void checkRange(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before or equal to end date");
        }
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}

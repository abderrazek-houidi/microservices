package tn.fst.achat.facture.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.fst.achat.facture.clients.FournisseurDto;
import tn.fst.achat.facture.clients.ProduitDto;
import tn.fst.achat.facture.dto.DetailFactureRequest;
import tn.fst.achat.facture.dto.FactureRequest;
import tn.fst.achat.facture.entities.Facture;
import tn.fst.achat.facture.exceptions.DependencyUnavailableException;
import tn.fst.achat.facture.repositories.FactureRepository;

/** Invoice computation with prices from product-service and supplier check in fournisseur-service. */
class FactureServiceTest {

    private FactureRepository repository;
    private RemoteServices remote;
    private FactureService service;

    @BeforeEach
    void setUp() {
        repository = mock(FactureRepository.class);
        remote = mock(RemoteServices.class);
        service = new FactureService(repository, remote);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void linesArePricedAndDiscountedLikeTheMonolith() {
        when(remote.lookupFournisseur(1L)).thenReturn(
                FournisseurLookup.available(new FournisseurDto(1L, "F-001", "TechDistrib", "CONVENTIONNE")));
        when(remote.getProduits(any())).thenReturn(Map.of(
                1L, new ProduitDto(1L, "PROD-PAPER", "Printer paper", 5.5f, null, null),
                3L, new ProduitDto(3L, "PROD-MOUSE", "Wireless mouse", 25f, null, null)));

        Facture f = service.add(new FactureRequest(0, 0, null, null, null, 1L, List.of(
                new DetailFactureRequest(1L, 10, 10),
                new DetailFactureRequest(3L, 2, null))));

        // 10 x 5.5 = 55, minus 10 % = 49.5 ; 2 x 25 = 50 ; total 99.5, discount 5.5
        assertThat(f.getMontantFacture()).isCloseTo(99.5f, within(0.001f));
        assertThat(f.getMontantRemise()).isCloseTo(5.5f, within(0.001f));
        assertThat(f.getDetailsFacture()).hasSize(2);
        assertThat(f.getDetailsFacture().get(0).getLibelleProduit()).isEqualTo("Printer paper");
        assertThat(f.getFournisseurId()).isEqualTo(1L);
        assertThat(f.getDateCreationFacture()).isEqualTo(LocalDate.now());
    }

    @Test
    void invoiceIsRefusedWhenSupplierCannotBeVerified() {
        when(remote.lookupFournisseur(1L)).thenReturn(FournisseurLookup.unavailable("fournisseur-service is down"));

        FactureRequest request = new FactureRequest(0, 0, null, null, null, 1L, null);
        assertThatThrownBy(() -> service.add(request)).isInstanceOf(DependencyUnavailableException.class);
    }

    @Test
    void totalIsRoundedToCents() {
        LocalDate start = LocalDate.of(2026, 11, 1);
        LocalDate end = LocalDate.of(2026, 11, 30);
        when(repository.totalBetween(start, end)).thenReturn(406.29998779296875);

        assertThat(service.totalBetween(start, end)).isEqualTo(406.3);
    }

    @Test
    void invertedPeriodIsRejected() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 11, 1);

        assertThatThrownBy(() -> service.totalBetween(start, end)).isInstanceOf(IllegalArgumentException.class);
    }
}

package tn.fst.achat.reglement.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.fst.achat.reglement.clients.FactureDto;
import tn.fst.achat.reglement.dto.RecouvrementResponse;
import tn.fst.achat.reglement.entities.Reglement;
import tn.fst.achat.reglement.exceptions.InvalidPaymentException;
import tn.fst.achat.reglement.repositories.ReglementRepository;

/** Payment rules: what remains due comes from the invoice in facture-service. */
class ReglementServiceTest {

    private static final LocalDate START = LocalDate.of(2026, 11, 1);
    private static final LocalDate END = LocalDate.of(2026, 11, 30);

    private ReglementRepository repository;
    private RemoteServices remote;
    private ReglementService service;

    @BeforeEach
    void setUp() {
        repository = mock(ReglementRepository.class);
        remote = mock(RemoteServices.class);
        service = new ReglementService(repository, remote);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(remote.getFacture(1L)).thenReturn(new FactureDto(1L, 269.8f, START, false));
    }

    @Test
    void remainingAmountIsComputed() {
        when(repository.totalPaidForFacture(1L)).thenReturn(150.0);

        Reglement r = service.add(payment(100));

        assertThat(r.getMontantRestant()).isEqualTo(19.8f);
        assertThat(r.getPayee()).isFalse();
    }

    @Test
    void lastPaymentSettlesTheInvoice() {
        when(repository.totalPaidForFacture(1L)).thenReturn(250.0);

        Reglement r = service.add(payment(19.8f));

        assertThat(r.getMontantRestant()).isZero();
        assertThat(r.getPayee()).isTrue();
    }

    @Test
    void overpaymentIsRefused() {
        when(repository.totalPaidForFacture(1L)).thenReturn(250.0);

        assertThatThrownBy(() -> service.add(payment(50)))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessageContaining("exceeds the amount still due");
    }

    @Test
    void cancelledInvoiceCannotBePaid() {
        when(remote.getFacture(3L)).thenReturn(new FactureDto(3L, 179f, START, true));
        Reglement r = payment(10);
        r.setFactureId(3L);

        assertThatThrownBy(() -> service.add(r)).isInstanceOf(InvalidPaymentException.class);
    }

    @Test
    void recoveryRateIsPaymentsOverInvoices() {
        when(repository.revenueBetween(START, END)).thenReturn(286.5);
        when(remote.getTotalFactures(START, END)).thenReturn(406.3);

        RecouvrementResponse rate = service.recouvrement(START, END);

        assertThat(rate.pourcentageRecouvrement()).isEqualTo(70.51);
    }

    @Test
    void recoveryRateIsZeroWithoutInvoices() {
        when(repository.revenueBetween(START, END)).thenReturn(0.0);
        when(remote.getTotalFactures(START, END)).thenReturn(0.0);

        assertThat(service.recouvrement(START, END).pourcentageRecouvrement()).isZero();
    }

    private static Reglement payment(float amount) {
        Reglement r = new Reglement();
        r.setFactureId(1L);
        r.setMontantPaye(amount);
        r.setDateReglement(END);
        return r;
    }
}

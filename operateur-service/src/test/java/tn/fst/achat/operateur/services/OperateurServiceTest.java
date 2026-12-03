package tn.fst.achat.operateur.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import tn.fst.achat.operateur.entities.Operateur;
import tn.fst.achat.operateur.repositories.OperateurRepository;

class OperateurServiceTest {

    private OperateurRepository repository;
    private RemoteServices remote;
    private BCryptPasswordEncoder encoder;
    private OperateurService service;

    @BeforeEach
    void setUp() {
        repository = mock(OperateurRepository.class);
        remote = mock(RemoteServices.class);
        encoder = new BCryptPasswordEncoder(4);
        service = new OperateurService(repository, encoder, remote);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void passwordIsStoredAsBcryptHash() {
        Operateur o = new Operateur();
        o.setPassword("secret");

        Operateur saved = service.add(o);

        assertThat(saved.getPassword()).startsWith("$2a$").isNotEqualTo("secret");
        assertThat(encoder.matches("secret", saved.getPassword())).isTrue();
    }

    @Test
    void invoiceMovesFromItsPreviousOperator() {
        Operateur ali = operateur(1L, 3L);
        Operateur sarra = operateur(2L);
        when(repository.findById(2L)).thenReturn(Optional.of(sarra));
        when(repository.findByFacture(3L)).thenReturn(List.of(ali));

        Operateur result = service.assignFacture(2L, 3L);

        verify(remote).getFacture(3L);
        verify(repository).flush();
        assertThat(result.getFactureIds()).containsExactly(3L);
        assertThat(ali.getFactureIds()).isEmpty();
    }

    private static Operateur operateur(Long id, Long... factures) {
        Operateur o = new Operateur();
        o.setIdOperateur(id);
        o.setFactureIds(new HashSet<>(Set.of(factures)));
        return o;
    }
}

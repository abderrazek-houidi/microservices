package tn.fst.achat.fournisseur.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.fst.achat.fournisseur.entities.CategorieFournisseur;
import tn.fst.achat.fournisseur.entities.DetailFournisseur;
import tn.fst.achat.fournisseur.entities.Fournisseur;
import tn.fst.achat.fournisseur.entities.SecteurActivite;
import tn.fst.achat.fournisseur.exceptions.FournisseurNotFoundException;
import tn.fst.achat.fournisseur.exceptions.SecteurActiviteNotFoundException;
import tn.fst.achat.fournisseur.repositories.FournisseurRepository;
import tn.fst.achat.fournisseur.repositories.SecteurActiviteRepository;

class FournisseurServiceTest {

    private FournisseurRepository fournisseurs;
    private SecteurActiviteRepository secteurs;
    private FournisseurService service;

    @BeforeEach
    void setUp() {
        fournisseurs = mock(FournisseurRepository.class);
        secteurs = mock(SecteurActiviteRepository.class);
        service = new FournisseurService(fournisseurs, secteurs);
        when(fournisseurs.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void searchTrimsTheTerm() {
        service.search("  tech ", CategorieFournisseur.ORDINAIRE);
        verify(fournisseurs).search("tech", CategorieFournisseur.ORDINAIRE);
    }

    @Test
    void updateKeepsDetailsWhenNoneGiven() {
        Fournisseur existing = new Fournisseur();
        existing.setIdFournisseur(1L);
        DetailFournisseur detail = new DetailFournisseur();
        existing.setDetailFournisseur(detail);
        when(fournisseurs.findById(1L)).thenReturn(Optional.of(existing));

        Fournisseur changes = new Fournisseur();
        changes.setIdFournisseur(1L);
        changes.setLibelle("New name");
        Fournisseur updated = service.update(changes);

        assertThat(updated.getLibelle()).isEqualTo("New name");
        assertThat(updated.getDetailFournisseur()).isSameAs(detail);
    }

    @Test
    void sectorIsAssigned() {
        Fournisseur f = new Fournisseur();
        SecteurActivite it = new SecteurActivite();
        it.setIdSecteurActivite(2L);
        when(fournisseurs.findById(1L)).thenReturn(Optional.of(f));
        when(secteurs.findById(2L)).thenReturn(Optional.of(it));

        assertThat(service.assignSecteurActivite(1L, 2L).getSecteurActivites()).containsExactly(it);
    }

    @Test
    void unknownSupplierOrSectorIsReported() {
        when(fournisseurs.findById(9L)).thenReturn(Optional.empty());
        when(fournisseurs.findById(1L)).thenReturn(Optional.of(new Fournisseur()));
        when(secteurs.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.retrieve(9L)).isInstanceOf(FournisseurNotFoundException.class);
        assertThatThrownBy(() -> service.assignSecteurActivite(1L, 9L))
                .isInstanceOf(SecteurActiviteNotFoundException.class);
    }
}

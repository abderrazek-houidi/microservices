package tn.fst.achat.fournisseur.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record DetailFournisseurRequest(
        @Email String email,
        LocalDate dateDebutCollaboration,
        @NotBlank String adresse,
        @NotBlank String matricule) {
}

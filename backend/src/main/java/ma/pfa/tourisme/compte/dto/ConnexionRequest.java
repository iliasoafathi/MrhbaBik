package ma.pfa.tourisme.compte.dto;

import jakarta.validation.constraints.NotBlank;

public record ConnexionRequest(
        @NotBlank String email,
        @NotBlank String motDePasse) {
}

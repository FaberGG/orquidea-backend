package com.orquidea.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Confirmación para eliminar la cuenta del usuario autenticado")
public class AccountDeletionRequest {

    /** Se pide de nuevo para que un token robado no baste para borrar la cuenta. */
    @NotBlank(message = "La contraseña es obligatoria.")
    @Schema(description = "Contraseña actual de la cuenta", example = "MiClaveSegura123")
    private String contrasena;
}

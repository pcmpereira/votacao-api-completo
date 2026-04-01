package com.example.votacao.dto;

import com.example.votacao.entity.TipoVoto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record RegistrarVotoRequest(
        @NotNull(message = "O associadoId é obrigatório")
        Long associadoId,

        @NotBlank(message = "O cpf é obrigatório")
        @Pattern(regexp = "\\d{11}", message = "O cpf deve conter 11 dígitos numéricos")
        String cpf,

        @NotNull(message = "O voto é obrigatório")
        TipoVoto voto
) {
}

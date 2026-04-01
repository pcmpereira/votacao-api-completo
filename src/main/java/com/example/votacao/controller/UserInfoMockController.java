package com.example.votacao.controller;

import com.example.votacao.dto.UserInfoResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mock/users")
public class UserInfoMockController {

    private static final String ABLE_TO_VOTE = "ABLE_TO_VOTE";
    private static final String UNABLE_TO_VOTE = "UNABLE_TO_VOTE";

    @GetMapping("/{cpf}")
    public ResponseEntity<UserInfoResponse> consultarCpf(@PathVariable String cpf) {
        if (!cpfValido(cpf)) {
            return ResponseEntity.notFound().build();
        }

        String status = cpfTerminaComDigitoPar(cpf) ? ABLE_TO_VOTE : UNABLE_TO_VOTE;
        return ResponseEntity.ok(new UserInfoResponse(status));
    }

    private boolean cpfValido(String cpf) {
        if (cpf == null || !cpf.matches("\\d{11}")) {
            return false;
        }

        if (cpf.chars().distinct().count() == 1) {
            return false;
        }

        int primeiroDigito = calcularDigito(cpf, 9, 10);
        int segundoDigito = calcularDigito(cpf, 10, 11);

        return primeiroDigito == Character.getNumericValue(cpf.charAt(9))
                && segundoDigito == Character.getNumericValue(cpf.charAt(10));
    }

    private boolean cpfTerminaComDigitoPar(String cpf) {
        int ultimoDigito = Character.getNumericValue(cpf.charAt(10));
        return ultimoDigito % 2 == 0;
    }

    private int calcularDigito(String cpf, int tamanhoBase, int pesoInicial) {
        int soma = 0;
        for (int i = 0; i < tamanhoBase; i++) {
            soma += Character.getNumericValue(cpf.charAt(i)) * (pesoInicial - i);
        }

        int resto = 11 - (soma % 11);
        return resto > 9 ? 0 : resto;
    }
}

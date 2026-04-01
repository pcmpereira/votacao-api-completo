package com.example.votacao.service;

import com.example.votacao.client.UserInfoClient;
import com.example.votacao.dto.UserInfoResponse;
import com.example.votacao.exception.AssociadoNaoHabilitadoException;
import com.example.votacao.exception.IntegracaoExternaException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AssociadoHabilitacaoService {

    private static final String ABLE_TO_VOTE = "ABLE_TO_VOTE";
    private static final String UNABLE_TO_VOTE = "UNABLE_TO_VOTE";

    private final UserInfoClient userInfoClient;

    public void validarSePodeVotar(String cpf) {
        UserInfoResponse response = userInfoClient.consultarCpf(cpf);
        String status = response.status();

        if (ABLE_TO_VOTE.equalsIgnoreCase(status)) {
            return;
        }

        if (UNABLE_TO_VOTE.equalsIgnoreCase(status)) {
            throw new AssociadoNaoHabilitadoException("Associado não está habilitado para votar");
        }

        throw new IntegracaoExternaException("Status inesperado retornado pelo serviço externo: " + status);
    }
}

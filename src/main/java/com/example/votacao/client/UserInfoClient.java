package com.example.votacao.client;

import com.example.votacao.dto.UserInfoResponse;
import com.example.votacao.exception.CpfInvalidoException;
import com.example.votacao.exception.IntegracaoExternaException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class UserInfoClient {

    private static final Logger log = LoggerFactory.getLogger(UserInfoClient.class);

    private final RestClient externalRestClient;
    private final RestClient mockRestClient;
    private final ObjectMapper objectMapper;

    public UserInfoClient(RestClient.Builder builder,
                          ObjectMapper objectMapper,
                          @Value("${external.user-info.base-url}") String externalBaseUrl,
                          @Value("${external.user-info.mock-base-url:http://localhost:${server.port:8080}/mock}") String mockBaseUrl) {
        this.externalRestClient = builder.baseUrl(externalBaseUrl).build();
        this.mockRestClient = builder.baseUrl(mockBaseUrl).build();
        this.objectMapper = objectMapper;
    }

    public UserInfoResponse consultarCpf(String cpf) {
        try {
            return consultarNoEndpointOficial(cpf);
        } catch (CpfInvalidoException ex) {
            throw ex;
        } catch (IntegracaoExternaException ex) {
            log.warn("Falha ao consultar serviço oficial. CPF={} - fallback para mock. Motivo={}", cpf, ex.getMessage());
            return consultarNoMock(cpf);
        }
    }

    private UserInfoResponse consultarNoEndpointOficial(String cpf) {
        try {
            return externalRestClient.get()
                    .uri("/users/{cpf}", cpf)
                    .exchange((request, response) -> tratarResposta(response, true));
        } catch (CpfInvalidoException | IntegracaoExternaException ex) {
            throw ex;
        } catch (ResourceAccessException ex) {
            throw new IntegracaoExternaException("Falha de comunicação com o serviço externo de validação", ex);
        } catch (RestClientResponseException ex) {
            throw new IntegracaoExternaException("Erro ao consumir o serviço externo de validação", ex);
        }
    }

    private UserInfoResponse consultarNoMock(String cpf) {
        try {
            return mockRestClient.get()
                    .uri("/users/{cpf}", cpf)
                    .exchange((request, response) -> tratarResposta(response, false));
        } catch (CpfInvalidoException ex) {
            throw ex;
        } catch (ResourceAccessException ex) {
            throw new IntegracaoExternaException("Falha de comunicação com o mock de validação", ex);
        } catch (RestClientResponseException ex) {
            throw new IntegracaoExternaException("Erro ao consumir o mock de validação", ex);
        }
    }

    private UserInfoResponse tratarResposta(ClientHttpResponse response, boolean endpointOficial) {
        try {
            int status = response.getStatusCode().value();

            if (status == 404) {
                if (endpointOficial) {
                    MediaType contentType = response.getHeaders().getContentType();
                    String body = lerBody(response);
                    if (respostaIndicaEndpointQuebrado(contentType, body)) {
                        throw new IntegracaoExternaException("Endpoint oficial indisponível ou removido");
                    }
                }
                throw new CpfInvalidoException("CPF inválido");
            }

            if (status >= 500) {
                throw new IntegracaoExternaException(endpointOficial
                        ? "Serviço externo de validação indisponível"
                        : "Mock de validação indisponível");
            }

            String body = lerBody(response);

            if (status >= 200 && status < 300) {
                return desserializarResposta(body, endpointOficial ? "serviço externo" : "mock");
            }

            throw new IntegracaoExternaException((endpointOficial
                    ? "Falha ao validar CPF no serviço externo"
                    : "Falha ao validar CPF no mock") + ". HTTP " + status);

        } catch (IOException ex) {
            throw new IntegracaoExternaException(
                    endpointOficial
                            ? "Erro ao ler resposta do serviço externo de validação"
                            : "Erro ao ler resposta do mock de validação",
                    ex
            );
        }
    }

    private String lerBody(ClientHttpResponse response) throws IOException {
        if (response.getBody() == null) {
            return "";
        }
        return StreamUtils.copyToString(response.getBody(), StandardCharsets.UTF_8);
    }

    private UserInfoResponse desserializarResposta(String body, String origem) {
        try {
            UserInfoResponse response = objectMapper.readValue(body, UserInfoResponse.class);
            if (response == null || response.status() == null || response.status().isBlank()) {
                throw new IntegracaoExternaException("Resposta inválida do " + origem + " de validação");
            }
            return response;
        } catch (JsonProcessingException ex) {
            throw new IntegracaoExternaException("Resposta inválida do " + origem + " de validação", ex);
        }
    }

    private boolean respostaIndicaEndpointQuebrado(MediaType contentType, String body) {
        boolean html = contentType != null && MediaType.TEXT_HTML.isCompatibleWith(contentType);
        String normalizedBody = body == null ? "" : body.toLowerCase();
        return html
                || normalizedBody.contains("no such app")
                || normalizedBody.contains("herokucdn.com/error-pages/no-such-app");
    }
}

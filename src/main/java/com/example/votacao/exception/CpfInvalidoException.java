package com.example.votacao.exception;

public class CpfInvalidoException extends RegraNegocioException {
    public CpfInvalidoException(String message) {
        super(message);
    }
}

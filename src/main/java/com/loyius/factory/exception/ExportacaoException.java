package com.loyius.factory.exception;

public class ExportacaoException extends RuntimeException {

    public ExportacaoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}

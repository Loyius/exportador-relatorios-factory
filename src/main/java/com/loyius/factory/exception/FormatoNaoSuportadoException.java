package com.loyius.factory.exception;

import com.loyius.factory.model.FormatoRelatorio;

public class FormatoNaoSuportadoException extends RuntimeException {

    public FormatoNaoSuportadoException(FormatoRelatorio formato) {
        super("Formato de relatório não suportado: " + formato);
    }
}

package com.loyius.factory.exporter;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.model.FormatoRelatorio;

import java.util.List;

public interface Exporter {

    FormatoRelatorio formato();

    byte[] exportar(List<VendaDTO> vendas);

    String contentType();

    String extensao();
}
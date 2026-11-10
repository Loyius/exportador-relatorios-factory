package com.loyius.factory.exportador;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.model.FormatoRelatorio;

import java.util.List;

public interface Exportador {

    FormatoRelatorio formato();

    byte[] exportar(List<VendaDTO> vendas);

    String contentType();

    String extensao();
}

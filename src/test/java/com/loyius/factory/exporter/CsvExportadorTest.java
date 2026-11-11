package com.loyius.factory.exporter;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.model.FormatoRelatorio;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExportadorTest {

    private final CsvExportador exporter = new CsvExportador();

    @Test
    void deveExportarVendasComoCsv() {
        List<VendaDTO> vendas = List.of(
                new VendaDTO("Caneta", 10, new BigDecimal("1.50"), LocalDate.of(2026, 1, 5), "Ana"),
                new VendaDTO("Caderno", 3, new BigDecimal("12.90"), LocalDate.of(2026, 1, 6), "Bruno")
        );

        String csv = new String(exporter.exportar(vendas), StandardCharsets.UTF_8);
        String[] linhas = csv.split("\n");

        assertEquals("Produto;Quantidade;Valor Unitario;Data Venda;Vendedor", linhas[0]);
        assertEquals("Caneta;10;1,50;05/01/2026;Ana", linhas[1]);
        assertEquals("Caderno;3;12,90;06/01/2026;Bruno", linhas[2]);
    }

    @Test
    void deveExportarApenasCabecalhoQuandoListaVazia() {
        String csv = new String(exporter.exportar(List.of()), StandardCharsets.UTF_8);

        assertEquals("Produto;Quantidade;Valor Unitario;Data Venda;Vendedor\n", csv);
    }

    @Test
    void deveRetornarFormatoContentTypeEExtensaoCorretos() {
        assertEquals(FormatoRelatorio.CSV, exporter.formato());
        assertEquals("text/csv", exporter.contentType());
        assertEquals("csv", exporter.extensao());
    }

    @Test
    void conteudoDeveEstarCodificadoEmUtf8() {
        List<VendaDTO> vendas = List.of(
                new VendaDTO("Mochila", 1, new BigDecimal("99.00"), LocalDate.of(2026, 2, 1), "José")
        );

        String csv = new String(exporter.exportar(vendas), StandardCharsets.UTF_8);

        assertTrue(csv.contains("José"));
    }
}

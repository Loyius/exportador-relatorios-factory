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

class PdfExportadorTest {

    private final PdfExportador exporter = new PdfExportador();

    @Test
    void deveGerarPdfComEstruturaValida() {
        byte[] pdf = exporter.exportar(List.of());
        String conteudo = new String(pdf, StandardCharsets.ISO_8859_1);

        assertTrue(conteudo.startsWith("%PDF-1.4"));
        assertTrue(conteudo.contains("endstream"));
        assertTrue(conteudo.contains("trailer"));
        assertTrue(conteudo.endsWith("%%EOF"));
    }

    @Test
    void streamDeveConterLinhaDeCabecalhoMaisUmaPorVenda() {
        List<VendaDTO> vendas = List.of(
                new VendaDTO("Caneta", 10, new BigDecimal("1.50"), LocalDate.of(2026, 1, 5), "Ana"),
                new VendaDTO("Caderno", 3, new BigDecimal("12.90"), LocalDate.of(2026, 1, 6), "Bruno")
        );

        String conteudo = new String(exporter.exportar(vendas), StandardCharsets.ISO_8859_1);

        assertTrue(conteudo.contains("Caneta"));
        assertTrue(conteudo.contains("Caderno"));
        assertTrue(conteudo.contains("05/01/2026"));
        assertTrue(conteudo.contains("Produto"));
    }

    @Test
    void deveRetornarFormatoContentTypeEExtensaoCorretos() {
        assertEquals(FormatoRelatorio.PDF, exporter.formato());
        assertEquals("application/pdf", exporter.contentType());
        assertEquals("pdf", exporter.extensao());
    }

    @Test
    void deveDividirEmMultiplasPaginasQuandoExcedeLimitePorPagina() {
        List<VendaDTO> vendas = new java.util.ArrayList<>();
        for (int i = 0; i < 120; i++) {
            vendas.add(new VendaDTO("Produto " + i, 1, new BigDecimal("10.00"), LocalDate.of(2026, 1, 1), "Vendedor"));
        }

        String conteudo = new String(exporter.exportar(vendas), StandardCharsets.ISO_8859_1);

        int quantidadePaginas = conteudo.split("/Type /Page ", -1).length - 1;
        assertTrue(quantidadePaginas >= 2, "esperava mais de uma página para 120 vendas");
        assertTrue(conteudo.contains("/Count " + quantidadePaginas));
        assertTrue(conteudo.contains("Produto 0"));
        assertTrue(conteudo.contains("Produto 119"));
    }
}

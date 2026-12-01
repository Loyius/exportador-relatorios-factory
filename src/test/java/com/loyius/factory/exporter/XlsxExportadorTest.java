package com.loyius.factory.exporter;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.model.FormatoRelatorio;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XlsxExportadorTest {

    private final XlsxExportador exporter = new XlsxExportador();

    @Test
    void deveGerarZipValidoComPartesObrigatorias() throws IOException {
        byte[] xlsx = exporter.exportar(List.of());

        Map<String, String> entradas = lerEntradas(xlsx);

        assertTrue(entradas.containsKey("[Content_Types].xml"));
        assertTrue(entradas.containsKey("_rels/.rels"));
        assertTrue(entradas.containsKey("xl/workbook.xml"));
        assertTrue(entradas.containsKey("xl/_rels/workbook.xml.rels"));
        assertTrue(entradas.containsKey("xl/styles.xml"));
        assertTrue(entradas.containsKey("xl/worksheets/sheet1.xml"));
    }

    @Test
    void sheetDeveConterLinhaDeCabecalhoMaisUmaPorVenda() throws IOException {
        List<VendaDTO> vendas = List.of(
                new VendaDTO("Caneta", 10, new BigDecimal("1.50"), LocalDate.of(2026, 1, 5), "Ana"),
                new VendaDTO("Caderno", 3, new BigDecimal("12.90"), LocalDate.of(2026, 1, 6), "Bruno")
        );

        String sheetXml = lerEntradas(exporter.exportar(vendas)).get("xl/worksheets/sheet1.xml");

        int quantidadeLinhas = sheetXml.split("<row ").length - 1;
        assertEquals(3, quantidadeLinhas);
        assertTrue(sheetXml.contains("Caneta"));
        assertTrue(sheetXml.contains("Caderno"));
        assertTrue(sheetXml.contains("05/01/2026"));
        assertTrue(sheetXml.contains("<v>1.50</v>"));
    }

    @Test
    void deveRetornarFormatoContentTypeEExtensaoCorretos() {
        assertEquals(FormatoRelatorio.XLSX, exporter.formato());
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", exporter.contentType());
        assertEquals("xlsx", exporter.extensao());
    }

    private Map<String, String> lerEntradas(byte[] xlsx) throws IOException {
        Map<String, String> entradas = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(xlsx))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entradas.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return entradas;
    }
}

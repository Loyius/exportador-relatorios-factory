package com.loyius.factory.controller;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.exception.FormatoNaoSuportadoException;
import com.loyius.factory.exporter.Exporter;
import com.loyius.factory.factory.ExportadorFactory;
import com.loyius.factory.model.FormatoRelatorio;
import com.loyius.factory.service.VendaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(VendaExportController.class)
class VendaExportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ExportadorFactory exportadorFactory;

    @MockBean
    private VendaService vendaService;

    private final VendaDTO venda = new VendaDTO("Caneta", 10, new BigDecimal("1.50"), LocalDate.of(2026, 1, 5), "Ana");

    @Test
    void deveCadastrarVendaERetornar201() throws Exception {
        when(vendaService.cadastrar(any(VendaDTO.class))).thenReturn(venda);

        mockMvc.perform(post("/api/vendas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(venda)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    void deveExportarVendasNoFormatoSolicitado() throws Exception {
        Exporter csvExportador = criarExportadorFake(FormatoRelatorio.CSV, "text/csv", "csv", "conteudo-csv".getBytes(StandardCharsets.UTF_8));

        when(vendaService.listarTodas()).thenReturn(List.of(venda));
        when(exportadorFactory.criar(FormatoRelatorio.CSV)).thenReturn(csvExportador);

        mockMvc.perform(get("/api/vendas/exportar/CSV"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"vendas.csv\""))
                .andExpect(content().bytes("conteudo-csv".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void deveRetornar400QuandoFormatoNaoForSuportado() throws Exception {
        when(vendaService.listarTodas()).thenReturn(List.of());
        when(exportadorFactory.criar(FormatoRelatorio.XLSX)).thenThrow(new FormatoNaoSuportadoException(FormatoRelatorio.XLSX));

        mockMvc.perform(get("/api/vendas/exportar/XLSX"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoFormatoNaExistirNoEnum() throws Exception {
        mockMvc.perform(get("/api/vendas/exportar/DOCX"))
                .andExpect(status().isBadRequest());
    }

    private Exporter criarExportadorFake(FormatoRelatorio formato, String contentType, String extensao, byte[] conteudo) {
        return new Exporter() {
            @Override
            public FormatoRelatorio formato() {
                return formato;
            }

            @Override
            public byte[] exportar(List<VendaDTO> vendas) {
                return conteudo;
            }

            @Override
            public String contentType() {
                return contentType;
            }

            @Override
            public String extensao() {
                return extensao;
            }
        };
    }
}

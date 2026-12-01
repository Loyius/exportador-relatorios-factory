package com.loyius.factory.controller;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.exporter.Exporter;
import com.loyius.factory.factory.ExportadorFactory;
import com.loyius.factory.model.FormatoRelatorio;
import com.loyius.factory.service.VendaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vendas")
public class VendaExportController {

    private final ExportadorFactory exportadorFactory;
    private final VendaService vendaService;

    public VendaExportController(ExportadorFactory exportadorFactory, VendaService vendaService) {
        this.exportadorFactory = exportadorFactory;
        this.vendaService = vendaService;
    }

    @PostMapping
    public ResponseEntity<VendaDTO> cadastrar(@RequestBody VendaDTO venda) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vendaService.cadastrar(venda));
    }

    @GetMapping("/exportar/{formato}")
    public ResponseEntity<byte[]> exportar(@PathVariable FormatoRelatorio formato) {
        List<VendaDTO> vendas = vendaService.listarTodas();
        Exporter exportador = exportadorFactory.criar(formato);
        byte[] conteudo = exportador.exportar(vendas);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(exportador.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"vendas." + exportador.extensao() + "\"")
                .body(conteudo);
    }
}

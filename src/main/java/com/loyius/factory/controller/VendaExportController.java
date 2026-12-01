package com.loyius.factory.controller;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.exception.FormatoNaoSuportadoException;
import com.loyius.factory.exporter.Exporter;
import com.loyius.factory.factory.ExportadorFactory;
import com.loyius.factory.model.FormatoRelatorio;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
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

    public VendaExportController(ExportadorFactory exportadorFactory) {
        this.exportadorFactory = exportadorFactory;
    }

    @PostMapping("/exportar/{formato}")
    public ResponseEntity<byte[]> exportar(@PathVariable FormatoRelatorio formato, @RequestBody List<VendaDTO> vendas) {
        Exporter exportador = exportadorFactory.criar(formato);
        byte[] conteudo = exportador.exportar(vendas);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(exportador.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"vendas." + exportador.extensao() + "\"")
                .body(conteudo);
    }

    @ExceptionHandler(FormatoNaoSuportadoException.class)
    public ResponseEntity<String> tratarFormatoNaoSuportado(FormatoNaoSuportadoException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}

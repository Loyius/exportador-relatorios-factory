package com.loyius.factory.exporter;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.model.FormatoRelatorio;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Component
public class CsvExportador implements Exporter {

    private static final String SEPARADOR = ";";
    private static final String CABECALHO = "Produto;Quantidade;Valor Unitario;Data Venda;Vendedor";
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public FormatoRelatorio formato() {
        return FormatoRelatorio.CSV;
    }

    @Override
    public byte[] exportar(List<VendaDTO> vendas) {
        StringBuilder csv = new StringBuilder(CABECALHO).append('\n');
        for (VendaDTO venda : vendas) {
            csv.append(venda.produto()).append(SEPARADOR)
                    .append(venda.quantidade()).append(SEPARADOR)
                    .append(formatarValor(venda.valorUnitario())).append(SEPARADOR)
                    .append(venda.dataVenda().format(FORMATO_DATA)).append(SEPARADOR)
                    .append(venda.vendedor()).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String formatarValor(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "%,.2f", valor);
    }

    @Override
    public String contentType() {
        return "text/csv";
    }

    @Override
    public String extensao() {
        return "csv";
    }
}

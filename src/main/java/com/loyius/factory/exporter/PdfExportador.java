package com.loyius.factory.exporter;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.model.FormatoRelatorio;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Gera um .pdf mínimo escrevendo os objetos PDF à mão (sem Apache PDFBox).
 * O relatório é renderizado como texto monoespaçado em uma única página,
 * sem tabela real: cada venda é uma linha de texto alinhada por colunas.
 */
@Component
public class PdfExportador implements Exporter {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String CABECALHO =
            String.format("%-20s %-12s %-16s %-12s %s", "Produto", "Quantidade", "Valor Unitario", "Data Venda", "Vendedor");

    @Override
    public FormatoRelatorio formato() {
        return FormatoRelatorio.PDF;
    }

    @Override
    public byte[] exportar(List<VendaDTO> vendas) {
        List<String> linhas = new ArrayList<>();
        linhas.add(CABECALHO);
        for (VendaDTO venda : vendas) {
            linhas.add(String.format("%-20s %-12d %-16s %-12s %s",
                    venda.produto(),
                    venda.quantidade(),
                    formatarValor(venda.valorUnitario()),
                    venda.dataVenda().format(FORMATO_DATA),
                    venda.vendedor()));
        }

        return montarPdf(conteudoStream(linhas));
    }

    private String formatarValor(BigDecimal valor) {
        return String.format(Locale.of("pt", "BR"), "%,.2f", valor);
    }

    private String conteudoStream(List<String> linhas) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F1 10 Tf\n40 800 Td\n14 TL\n");
        boolean primeiraLinha = true;
        for (String linha : linhas) {
            if (!primeiraLinha) {
                stream.append("T*\n");
            }
            primeiraLinha = false;
            stream.append('(').append(escaparTexto(linha)).append(") Tj\n");
        }
        stream.append("ET");
        return stream.toString();
    }

    private String escaparTexto(String texto) {
        return texto
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private byte[] montarPdf(String conteudoTexto) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        List<Integer> offsets = new ArrayList<>();

        escrever(out, "%PDF-1.4\n");

        offsets.add(out.size());
        escrever(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        offsets.add(out.size());
        escrever(out, "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        offsets.add(out.size());
        escrever(out, "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                + "/Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>\nendobj\n");

        offsets.add(out.size());
        escrever(out, "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        offsets.add(out.size());
        byte[] streamBytes = conteudoTexto.getBytes(StandardCharsets.ISO_8859_1);
        escrever(out, "5 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
        out.write(streamBytes, 0, streamBytes.length);
        escrever(out, "\nendstream\nendobj\n");

        int xrefOffset = out.size();
        escrever(out, "xref\n0 6\n0000000000 65535 f \n");
        for (int offset : offsets) {
            escrever(out, String.format("%010d 00000 n \n", offset));
        }
        escrever(out, "trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF");

        return out.toByteArray();
    }

    private void escrever(ByteArrayOutputStream out, String texto) {
        byte[] bytes = texto.getBytes(StandardCharsets.ISO_8859_1);
        out.write(bytes, 0, bytes.length);
    }

    @Override
    public String contentType() {
        return "application/pdf";
    }

    @Override
    public String extensao() {
        return "pdf";
    }
}

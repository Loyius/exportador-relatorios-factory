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
 * O relatório é renderizado como texto monoespaçado, sem tabela real: cada
 * venda é uma linha de texto alinhada por colunas. Quando o número de linhas
 * excede o que cabe em uma página A4, o conteúdo é dividido em múltiplas
 * páginas, repetindo o cabeçalho em cada uma.
 */
@Component
public class PdfExportador implements Exporter {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String CABECALHO =
            String.format("%-20s %-12s %-16s %-12s %s", "Produto", "Quantidade", "Valor Unitario", "Data Venda", "Vendedor");

    /** Linhas de dados por página, deixando espaço para o cabeçalho repetido em cada uma. */
    private static final int LINHAS_DADOS_POR_PAGINA = 49;

    @Override
    public FormatoRelatorio formato() {
        return FormatoRelatorio.PDF;
    }

    @Override
    public byte[] exportar(List<VendaDTO> vendas) {
        List<String> linhasDados = new ArrayList<>();
        for (VendaDTO venda : vendas) {
            linhasDados.add(String.format("%-20s %-12d %-16s %-12s %s",
                    venda.produto(),
                    venda.quantidade(),
                    formatarValor(venda.valorUnitario()),
                    venda.dataVenda().format(FORMATO_DATA),
                    venda.vendedor()));
        }

        List<String> conteudosPorPagina = new ArrayList<>();
        for (List<String> linhasDaPagina : dividirEmPaginas(linhasDados)) {
            List<String> linhasComCabecalho = new ArrayList<>();
            linhasComCabecalho.add(CABECALHO);
            linhasComCabecalho.addAll(linhasDaPagina);
            conteudosPorPagina.add(conteudoStream(linhasComCabecalho));
        }

        return montarPdf(conteudosPorPagina);
    }

    private List<List<String>> dividirEmPaginas(List<String> linhasDados) {
        List<List<String>> paginas = new ArrayList<>();
        for (int inicio = 0; inicio < linhasDados.size(); inicio += LINHAS_DADOS_POR_PAGINA) {
            int fim = Math.min(inicio + LINHAS_DADOS_POR_PAGINA, linhasDados.size());
            paginas.add(linhasDados.subList(inicio, fim));
        }
        if (paginas.isEmpty()) {
            paginas.add(List.of());
        }
        return paginas;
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

    /**
     * Monta o PDF a partir do conteúdo de cada página. Para N páginas, os
     * objetos são numerados sequencialmente: 1=Catalog, 2=Pages, e para cada
     * página i (0-indexada) um objeto Page (id 3+2i) seguido do seu stream de
     * conteúdo (id 4+2i); a fonte compartilhada fecha a numeração.
     */
    private byte[] montarPdf(List<String> conteudosPorPagina) {
        int numeroPaginas = conteudosPorPagina.size();
        int idFonte = 3 + 2 * numeroPaginas;
        int[] offsets = new int[idFonte + 1];

        ByteArrayOutputStream out = new ByteArrayOutputStream();

        escrever(out, "%PDF-1.4\n");

        offsets[1] = out.size();
        escrever(out, "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < numeroPaginas; i++) {
            kids.append(3 + 2 * i).append(" 0 R ");
        }

        offsets[2] = out.size();
        escrever(out, "2 0 obj\n<< /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + numeroPaginas + " >>\nendobj\n");

        for (int i = 0; i < numeroPaginas; i++) {
            int idPagina = 3 + 2 * i;
            int idConteudo = idPagina + 1;

            offsets[idPagina] = out.size();
            escrever(out, idPagina + " 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] "
                    + "/Resources << /Font << /F1 " + idFonte + " 0 R >> >> /Contents " + idConteudo + " 0 R >>\nendobj\n");

            byte[] streamBytes = conteudosPorPagina.get(i).getBytes(StandardCharsets.ISO_8859_1);
            offsets[idConteudo] = out.size();
            escrever(out, idConteudo + " 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n");
            out.write(streamBytes, 0, streamBytes.length);
            escrever(out, "\nendstream\nendobj\n");
        }

        offsets[idFonte] = out.size();
        escrever(out, idFonte + " 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        int xrefOffset = out.size();
        int totalObjetos = idFonte;
        escrever(out, "xref\n0 " + (totalObjetos + 1) + "\n0000000000 65535 f \n");
        for (int idObjeto = 1; idObjeto <= totalObjetos; idObjeto++) {
            escrever(out, String.format("%010d 00000 n \n", offsets[idObjeto]));
        }
        escrever(out, "trailer\n<< /Size " + (totalObjetos + 1) + " /Root 1 0 R >>\nstartxref\n" + xrefOffset + "\n%%EOF");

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

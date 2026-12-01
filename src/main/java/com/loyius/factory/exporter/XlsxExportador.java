package com.loyius.factory.exporter;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.exception.ExportacaoException;
import com.loyius.factory.model.FormatoRelatorio;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Gera um .xlsx mínimo (pacote OOXML) escrevendo as partes XML à mão, sem
 * Apache POI. Por isso não há formatação de célula: valores numéricos e
 * datas (como texto) são gravados crus.
 */
@Component
public class XlsxExportador implements Exporter {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String[] CABECALHO = {"Produto", "Quantidade", "Valor Unitario", "Data Venda", "Vendedor"};

    @Override
    public FormatoRelatorio formato() {
        return FormatoRelatorio.XLSX;
    }

    @Override
    public byte[] exportar(List<VendaDTO> vendas) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(bytes)) {

            escreverEntry(zip, "[Content_Types].xml", conteudoTypes());
            escreverEntry(zip, "_rels/.rels", conteudoRelsRaiz());
            escreverEntry(zip, "xl/workbook.xml", conteudoWorkbook());
            escreverEntry(zip, "xl/_rels/workbook.xml.rels", conteudoWorkbookRels());
            escreverEntry(zip, "xl/styles.xml", conteudoStyles());
            escreverEntry(zip, "xl/worksheets/sheet1.xml", conteudoSheet(vendas));

            zip.finish();
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new ExportacaoException("Falha ao gerar relatório XLSX", e);
        }
    }

    private void escreverEntry(ZipOutputStream zip, String nome, String conteudo) throws IOException {
        zip.putNextEntry(new ZipEntry(nome));
        zip.write(conteudo.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private String conteudoTypes() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                + "</Types>";
    }

    private String conteudoRelsRaiz() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                + "</Relationships>";
    }

    private String conteudoWorkbook() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"Vendas\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
                + "</workbook>";
    }

    private String conteudoWorkbookRels() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                + "</Relationships>";
    }

    private String conteudoStyles() {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<fonts count=\"1\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                + "<fills count=\"1\"><fill><patternFill patternType=\"none\"/></fill></fills>"
                + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                + "<cellXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellXfs>"
                + "</styleSheet>";
    }

    private String conteudoSheet(List<VendaDTO> vendas) {
        StringBuilder sheet = new StringBuilder();
        sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
                .append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
                .append("<sheetData>");

        sheet.append(linhaTexto(1, CABECALHO));

        int numeroLinha = 2;
        for (VendaDTO venda : vendas) {
            sheet.append("<row r=\"").append(numeroLinha).append("\">")
                    .append(celulaTexto(colunaCelula(0, numeroLinha), venda.produto()))
                    .append(celulaNumerica(colunaCelula(1, numeroLinha), String.valueOf(venda.quantidade())))
                    .append(celulaNumerica(colunaCelula(2, numeroLinha), venda.valorUnitario().toPlainString()))
                    .append(celulaTexto(colunaCelula(3, numeroLinha), venda.dataVenda().format(FORMATO_DATA)))
                    .append(celulaTexto(colunaCelula(4, numeroLinha), venda.vendedor()))
                    .append("</row>");
            numeroLinha++;
        }

        sheet.append("</sheetData></worksheet>");
        return sheet.toString();
    }

    private String linhaTexto(int numeroLinha, String[] valores) {
        StringBuilder row = new StringBuilder("<row r=\"").append(numeroLinha).append("\">");
        for (int coluna = 0; coluna < valores.length; coluna++) {
            row.append(celulaTexto(colunaCelula(coluna, numeroLinha), valores[coluna]));
        }
        return row.append("</row>").toString();
    }

    private String colunaCelula(int indiceColuna, int numeroLinha) {
        char letra = (char) ('A' + indiceColuna);
        return letra + String.valueOf(numeroLinha);
    }

    private String celulaTexto(String referencia, String valor) {
        return "<c r=\"" + referencia + "\" t=\"inlineStr\"><is><t>" + escaparXml(valor) + "</t></is></c>";
    }

    private String celulaNumerica(String referencia, String valor) {
        return "<c r=\"" + referencia + "\"><v>" + valor + "</v></c>";
    }

    private String escaparXml(String valor) {
        return valor
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    @Override
    public String contentType() {
        return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    }

    @Override
    public String extensao() {
        return "xlsx";
    }
}

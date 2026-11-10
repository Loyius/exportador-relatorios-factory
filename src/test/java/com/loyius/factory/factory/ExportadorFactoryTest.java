package com.loyius.factory.factory;

import com.loyius.factory.dto.VendaDTO;
import com.loyius.factory.exception.FormatoNaoSuportadoException;
import com.loyius.factory.exportador.Exportador;
import com.loyius.factory.model.FormatoRelatorio;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExportadorFactoryTest {

    private static class FakeExportador implements Exportador {

        private final FormatoRelatorio formato;

        private FakeExportador(FormatoRelatorio formato) {
            this.formato = formato;
        }

        @Override
        public FormatoRelatorio formato() {
            return formato;
        }

        @Override
        public byte[] exportar(List<VendaDTO> vendas) {
            return new byte[0];
        }

        @Override
        public String contentType() {
            return "application/octet-stream";
        }

        @Override
        public String extensao() {
            return "fake";
        }
    }

    @Test
    void deveCriarExportadorRegistrado() {
        FakeExportador fakeCsv = new FakeExportador(FormatoRelatorio.CSV);
        FakeExportador fakePdf = new FakeExportador(FormatoRelatorio.PDF);
        ExportadorFactory factory = new ExportadorFactory(List.of(fakeCsv, fakePdf));

        Exportador resultado = factory.criar(FormatoRelatorio.CSV);

        assertSame(fakeCsv, resultado);
    }

    @Test
    void deveLancarExcecaoParaFormatoNaoRegistrado() {
        ExportadorFactory factory = new ExportadorFactory(List.of(new FakeExportador(FormatoRelatorio.CSV)));

        assertThrows(FormatoNaoSuportadoException.class, () -> factory.criar(FormatoRelatorio.XLSX));
    }

    @Test
    void deveLancarExcecaoParaFormatosDuplicadosNaConstrucao() {
        List<Exportador> exportadores = List.of(
                new FakeExportador(FormatoRelatorio.CSV),
                new FakeExportador(FormatoRelatorio.CSV)
        );

        assertThrows(IllegalStateException.class, () -> new ExportadorFactory(exportadores));
    }

    @Test
    void deveRetornarFormatosDisponiveisCorretos() {
        ExportadorFactory factory = new ExportadorFactory(List.of(
                new FakeExportador(FormatoRelatorio.CSV),
                new FakeExportador(FormatoRelatorio.PDF)
        ));

        Set<FormatoRelatorio> formatos = factory.formatosDisponiveis();

        assertEquals(Set.of(FormatoRelatorio.CSV, FormatoRelatorio.PDF), formatos);
    }

    @Test
    void formatosDisponiveisDeveSerImutavel() {
        ExportadorFactory factory = new ExportadorFactory(List.of(new FakeExportador(FormatoRelatorio.CSV)));

        Set<FormatoRelatorio> formatos = factory.formatosDisponiveis();

        assertThrows(UnsupportedOperationException.class, () -> formatos.add(FormatoRelatorio.PDF));
    }

    @Test
    void deveTratarListaVaziaDeExportadores() {
        ExportadorFactory factory = new ExportadorFactory(List.of());

        assertTrue(factory.formatosDisponiveis().isEmpty());
        assertThrows(FormatoNaoSuportadoException.class, () -> factory.criar(FormatoRelatorio.CSV));
    }
}

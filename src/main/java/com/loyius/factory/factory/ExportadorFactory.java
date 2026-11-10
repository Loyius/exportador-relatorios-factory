package com.loyius.factory.factory;

import com.loyius.factory.exception.FormatoNaoSuportadoException;
import com.loyius.factory.exportador.Exportador;
import com.loyius.factory.model.FormatoRelatorio;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ExportadorFactory {

    private final Map<FormatoRelatorio, Exportador> exportadoresPorFormato;

    /**
     * Novos formatos não exigem alteração desta classe: basta criar uma
     * implementação de {@link Exportador} anotada como bean, pois a factory
     * descobre todas as implementações via injeção e monta o mapa em tempo
     * de inicialização.
     */
    public ExportadorFactory(List<Exportador> exportadores) {
        Map<FormatoRelatorio, Exportador> mapa = new EnumMap<>(FormatoRelatorio.class);
        for (Exportador exportador : exportadores) {
            Exportador existente = mapa.putIfAbsent(exportador.formato(), exportador);
            if (existente != null) {
                throw new IllegalStateException(
                        "Formato duplicado ao registrar exportadores: " + exportador.formato());
            }
        }
        this.exportadoresPorFormato = mapa;
    }

    public Exportador criar(FormatoRelatorio formato) {
        Exportador exportador = exportadoresPorFormato.get(formato);
        if (exportador == null) {
            throw new FormatoNaoSuportadoException(formato);
        }
        return exportador;
    }

    public Set<FormatoRelatorio> formatosDisponiveis() {
        return Set.copyOf(exportadoresPorFormato.keySet());
    }
}

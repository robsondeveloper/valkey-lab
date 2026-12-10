package br.gov.mt.pjc.valkeylab.shared.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

/**
 * Entrada de um Stream. O id gerado pelo Valkey tem o formato {@code <milissegundos>-<sequência>},
 * por isso dá para extrair dele o instante em que o evento foi gravado.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoStreamDto {
    private String id;
    private LocalDateTime timestamp;
    private Map<String, String> campos;

    public static EventoStreamDto de(String id, Map<String, String> campos) {
        return new EventoStreamDto(id, extrairInstante(id), campos);
    }

    private static LocalDateTime extrairInstante(String id) {
        try {
            long milissegundos = Long.parseLong(id.substring(0, id.indexOf('-')));
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(milissegundos), ZoneId.systemDefault());
        } catch (RuntimeException excecao) {
            return null;
        }
    }
}

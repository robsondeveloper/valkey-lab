package br.gov.mt.pjc.valkeylab.features.fila.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FilaDto {
    /** Ordem crua do LRANGE: índice 0 = LEFT (fim da fila); último = RIGHT (próxima a sair). */
    private List<TarefaDto> pendentes;
    /** Índice 0 = processada mais recentemente. */
    private List<TarefaDto> concluidas;
    private long totalPendentes;
}

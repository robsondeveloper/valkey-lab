package br.gov.mt.pjc.valkeylab.features.fila.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TarefaDto {
    private String id;
    private String descricao;
    private boolean urgente;
    private LocalDateTime criadaEm;
}

package br.gov.mt.pjc.valkeylab.features.streams.dtos;

import br.gov.mt.pjc.valkeylab.shared.dtos.EventoStreamDto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StreamDto {
    private String chave;
    private long tamanho;
    private List<EventoStreamDto> eventos;
}

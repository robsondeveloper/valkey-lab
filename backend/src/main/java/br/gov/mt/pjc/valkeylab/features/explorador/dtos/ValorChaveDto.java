package br.gov.mt.pjc.valkeylab.features.explorador.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ValorChaveDto {
    private String chave;
    private String tipo;
    private long ttl;
    /**
     * string → texto; hash → objeto; list/set → array de textos;
     * zset → [{membro, score}]; stream → [{id, timestamp, campos}].
     */
    private Object valor;
}

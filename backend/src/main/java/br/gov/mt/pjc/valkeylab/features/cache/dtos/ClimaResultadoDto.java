package br.gov.mt.pjc.valkeylab.features.cache.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ClimaResultadoDto {
    public static final String ORIGEM_CACHE = "CACHE";
    public static final String ORIGEM_FONTE = "FONTE";

    /** CACHE (cache hit) ou FONTE (cache miss: dado buscado na API lenta). */
    private String origem;
    private String chave;
    private long ttlRestante;
    private ClimaDto clima;
}

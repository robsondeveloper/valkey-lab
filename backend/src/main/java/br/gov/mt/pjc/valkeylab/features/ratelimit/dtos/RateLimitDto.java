package br.gov.mt.pjc.valkeylab.features.ratelimit.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RateLimitDto {
    private String usuario;
    private String chave;
    private boolean permitido;
    private long contagem;
    private int limite;
    private long restantes;
    private long ttlRestante;
}

package br.gov.mt.pjc.valkeylab.features.ranking.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JogadorRankingDto {
    /** 1 = líder; nulo quando a consulta não calcula a posição (ex.: faixa de pontos). */
    private Long posicao;
    private String jogador;
    private long pontos;
}

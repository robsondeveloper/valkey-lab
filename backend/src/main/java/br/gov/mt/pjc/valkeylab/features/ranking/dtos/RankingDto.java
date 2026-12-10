package br.gov.mt.pjc.valkeylab.features.ranking.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RankingDto {
    private List<JogadorRankingDto> jogadores;
    private long totalJogadores;
}

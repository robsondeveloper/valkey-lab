package br.gov.mt.pjc.valkeylab.features.ranking.dtos;

import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PontuacaoRequestDto {

    @NotBlank(message = "Jogador é obrigatório")
    @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR)
    @Schema(examples = "ana")
    private String jogador;

    /** Pode ser negativo (penalidade), mas não zero. */
    @NotNull(message = "Pontos é obrigatório")
    @Min(value = -100000, message = "O mínimo é -100000 pontos")
    @Max(value = 100000, message = "O máximo é 100000 pontos")
    @Schema(examples = "50")
    private Long pontos;
}

package br.gov.mt.pjc.valkeylab.features.ratelimit.dtos;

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
public class RateLimitRequestDto {

    @NotBlank(message = "Usuário é obrigatório")
    @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR)
    @Schema(examples = "ana")
    private String usuario;

    @NotNull(message = "Limite é obrigatório")
    @Min(value = 1, message = "O limite mínimo é 1")
    @Max(value = 100, message = "O limite máximo é 100")
    @Schema(examples = "5")
    private Integer limite;

    @NotNull(message = "Janela é obrigatória")
    @Min(value = 1, message = "A janela mínima é 1 segundo")
    @Max(value = 300, message = "A janela máxima é 300 segundos")
    @Schema(examples = "10")
    private Integer janelaSegundos;
}

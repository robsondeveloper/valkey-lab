package br.gov.mt.pjc.valkeylab.features.streams.dtos;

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
public class LeituraRequestDto {

    @NotBlank(message = "Consumidor é obrigatório")
    @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR)
    @Schema(examples = "worker-1")
    private String consumidor;

    @NotNull(message = "Quantidade é obrigatória")
    @Min(value = 1, message = "A quantidade mínima é 1")
    @Max(value = 10, message = "A quantidade máxima é 10")
    @Schema(examples = "1")
    private Integer quantidade;
}

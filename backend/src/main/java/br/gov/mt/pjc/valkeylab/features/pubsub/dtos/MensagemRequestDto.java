package br.gov.mt.pjc.valkeylab.features.pubsub.dtos;

import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MensagemRequestDto {

    @NotBlank(message = "Canal é obrigatório")
    @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR)
    @Schema(examples = "geral")
    private String canal;

    @NotBlank(message = "Autor é obrigatório")
    @Size(max = 30, message = "Autor deve ter no máximo 30 caracteres")
    @Schema(examples = "Ana")
    private String autor;

    @NotBlank(message = "Texto é obrigatório")
    @Size(max = 280, message = "Texto deve ter no máximo 280 caracteres")
    @Schema(examples = "Olá, pessoal!")
    private String texto;
}

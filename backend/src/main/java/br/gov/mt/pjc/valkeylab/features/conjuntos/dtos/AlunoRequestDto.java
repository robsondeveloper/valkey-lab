package br.gov.mt.pjc.valkeylab.features.conjuntos.dtos;

import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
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
public class AlunoRequestDto {

    @NotBlank(message = "Aluno é obrigatório")
    @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR)
    @Schema(examples = "ana")
    private String aluno;
}

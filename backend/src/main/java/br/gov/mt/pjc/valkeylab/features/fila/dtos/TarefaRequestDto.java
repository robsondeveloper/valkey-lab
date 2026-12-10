package br.gov.mt.pjc.valkeylab.features.fila.dtos;

import jakarta.validation.constraints.NotBlank;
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
public class TarefaRequestDto {

    @NotBlank(message = "Descrição é obrigatória")
    @Size(max = 120, message = "Descrição deve ter no máximo 120 caracteres")
    @Schema(examples = "Enviar e-mail de boas-vindas")
    private String descricao;

    /** Tarefas urgentes "furam a fila": entram pela direita, de onde o consumidor retira. */
    @Schema(examples = "false")
    private boolean urgente;
}

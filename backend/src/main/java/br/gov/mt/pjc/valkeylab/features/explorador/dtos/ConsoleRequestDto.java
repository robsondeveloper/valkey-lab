package br.gov.mt.pjc.valkeylab.features.explorador.dtos;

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
public class ConsoleRequestDto {

    @NotBlank(message = "Informe um comando")
    @Size(max = 2000, message = "Comando deve ter no máximo 2000 caracteres")
    @Schema(examples = "HGETALL lab:carrinho:ana")
    private String comando;
}

package br.gov.mt.pjc.valkeylab.features.streams.dtos;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConfirmacaoRequestDto {

    @NotEmpty(message = "Informe pelo menos um id")
    @Size(max = 100, message = "Confirme no máximo 100 ids por vez")
    @Schema(examples = "1765370000000-0")
    private List<String> ids;
}

package br.gov.mt.pjc.valkeylab.features.carrinho.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ItemCarrinhoRequestDto {

    @NotBlank(message = "Produto é obrigatório")
    @Schema(examples = "cafe")
    private String produtoId;

    /** Pode ser negativa para tirar unidades do carrinho. */
    @NotNull(message = "Quantidade é obrigatória")
    @Min(value = -99, message = "A quantidade mínima é -99")
    @Max(value = 99, message = "A quantidade máxima é 99")
    @Schema(examples = "1")
    private Integer quantidade;
}

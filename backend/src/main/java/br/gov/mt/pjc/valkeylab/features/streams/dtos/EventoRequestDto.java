package br.gov.mt.pjc.valkeylab.features.streams.dtos;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoRequestDto {

    @NotBlank(message = "Cliente é obrigatório")
    @Size(max = 60, message = "Cliente deve ter no máximo 60 caracteres")
    @Schema(examples = "Ana")
    private String cliente;

    @NotBlank(message = "Produto é obrigatório")
    @Size(max = 60, message = "Produto deve ter no máximo 60 caracteres")
    @Schema(examples = "Caneca Valkey")
    private String produto;

    @NotNull(message = "Valor é obrigatório")
    @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
    @DecimalMax(value = "1000000", message = "O valor máximo é 1000000")
    @Schema(examples = "49.90")
    private BigDecimal valor;
}

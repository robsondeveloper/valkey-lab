package br.gov.mt.pjc.valkeylab.features.ratelimit.dtos;

import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;

/**
 * Tipo concreto usado apenas para documentar no Swagger o corpo {@code ResultadoDto<RateLimitDto>}
 * (anotações {@code @Schema} não aceitam tipos genéricos).
 */
public class ResultadoRateLimitDto extends ResultadoDto<RateLimitDto> {
}

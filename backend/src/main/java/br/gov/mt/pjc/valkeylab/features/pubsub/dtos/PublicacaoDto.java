package br.gov.mt.pjc.valkeylab.features.pubsub.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PublicacaoDto {
    private String canal;
    private String chaveCanal;
    /** Quantos inscritos receberam a mensagem (resposta do PUBLISH). 0 = mensagem perdida. */
    private long receptores;
}

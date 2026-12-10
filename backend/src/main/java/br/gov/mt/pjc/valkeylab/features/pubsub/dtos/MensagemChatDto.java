package br.gov.mt.pjc.valkeylab.features.pubsub.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MensagemChatDto {
    private String canal;
    private String autor;
    private String texto;
    private LocalDateTime enviadaEm;
}

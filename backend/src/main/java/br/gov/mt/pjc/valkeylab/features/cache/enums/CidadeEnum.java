package br.gov.mt.pjc.valkeylab.features.cache.enums;

import jakarta.ws.rs.NotFoundException;
import lombok.Getter;

import java.util.Arrays;

@Getter
public enum CidadeEnum {
    CUIABA("cuiaba", "Cuiabá", 33),
    SAO_PAULO("sao-paulo", "São Paulo", 22),
    RIO_DE_JANEIRO("rio-de-janeiro", "Rio de Janeiro", 28),
    MANAUS("manaus", "Manaus", 31),
    PORTO_ALEGRE("porto-alegre", "Porto Alegre", 19),
    RECIFE("recife", "Recife", 29);

    private final String id;
    private final String nome;
    private final int temperaturaMedia;

    CidadeEnum(String id, String nome, int temperaturaMedia) {
        this.id = id;
        this.nome = nome;
        this.temperaturaMedia = temperaturaMedia;
    }

    public static CidadeEnum buscarPorId(String id) {
        return Arrays.stream(values())
                .filter(cidade -> cidade.id.equals(id))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Cidade não encontrada: " + id));
    }
}

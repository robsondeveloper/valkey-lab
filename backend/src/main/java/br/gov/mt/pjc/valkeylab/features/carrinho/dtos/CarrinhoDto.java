package br.gov.mt.pjc.valkeylab.features.carrinho.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CarrinhoDto {
    private String usuario;
    private String chave;
    private List<ItemCarrinhoDto> itens;
    private long quantidadeTotal;
    private BigDecimal valorTotal;
    private long ttlRestante;
}

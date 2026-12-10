package br.gov.mt.pjc.valkeylab.features.carrinho.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ItemCarrinhoDto {
    private String produtoId;
    private String nome;
    private BigDecimal preco;
    private long quantidade;
    private BigDecimal subtotal;
}

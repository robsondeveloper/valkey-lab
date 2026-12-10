package br.gov.mt.pjc.valkeylab.features.carrinho.enums;

import jakarta.ws.rs.NotFoundException;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/**
 * Catálogo fixo da loja de exemplo. Num sistema real viria do banco relacional; no Valkey
 * guardamos apenas o que muda o tempo todo: o conteúdo do carrinho.
 */
@Getter
public enum ProdutoEnum {
    CAFE("cafe", "Café especial 250 g", new BigDecimal("34.90")),
    CANECA("caneca", "Caneca Valkey", new BigDecimal("49.90")),
    CAMISETA("camiseta", "Camiseta \"KEYS * não!\"", new BigDecimal("79.90")),
    ADESIVOS("adesivos", "Kit de adesivos", new BigDecimal("12.00")),
    LIVRO("livro", "Livro de estruturas de dados", new BigDecimal("119.00")),
    TECLADO("teclado", "Teclado mecânico", new BigDecimal("349.00"));

    private final String id;
    private final String nome;
    private final BigDecimal preco;

    ProdutoEnum(String id, String nome, BigDecimal preco) {
        this.id = id;
        this.nome = nome;
        this.preco = preco;
    }

    public static Optional<ProdutoEnum> buscar(String id) {
        return Arrays.stream(values()).filter(produto -> produto.id.equals(id)).findFirst();
    }

    public static ProdutoEnum buscarPorId(String id) {
        return buscar(id).orElseThrow(() -> new NotFoundException("Produto não encontrado: " + id));
    }
}

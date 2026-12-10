package br.gov.mt.pjc.valkeylab.features.carrinho.services;

import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.CarrinhoDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.ItemCarrinhoDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.ItemCarrinhoRequestDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.ProdutoDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.enums.ProdutoEnum;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.hash.HashCommands;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Carrinho de compras como Hash: uma chave por usuário, um campo por produto.
 *
 * <pre>
 * lab:carrinho:ana  →  { cafe: "2", caneca: "1" }
 * </pre>
 * Vantagens sobre guardar o carrinho inteiro como JSON numa String: dá para alterar um único item
 * ({@code HINCRBY}, {@code HDEL}) sem ler e regravar o objeto todo, e de forma atômica.
 */
@ApplicationScoped
public class CarrinhoService {

    private static final String PREFIXO_CHAVE = Chaves.PREFIXO + "carrinho:";
    private static final long EXPIRACAO_SEGUNDOS = 30 * 60;

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    private HashCommands<String, String, String> hashes;

    @PostConstruct
    void inicializar() {
        hashes = redis.hash(String.class);
    }

    public List<ProdutoDto> listarProdutos() {
        return Arrays.stream(ProdutoEnum.values())
                .map(produto -> new ProdutoDto(produto.getId(), produto.getNome(), produto.getPreco()))
                .toList();
    }

    public ResultadoDto<CarrinhoDto> buscar(String usuario) {
        return registro.resultado(montarCarrinho(usuario));
    }

    public ResultadoDto<CarrinhoDto> adicionarItem(String usuario, ItemCarrinhoRequestDto request) {
        if (request.getQuantidade() == 0) {
            throw new BadRequestException("A quantidade deve ser diferente de zero");
        }
        ProdutoEnum produto = ProdutoEnum.buscarPorId(request.getProdutoId());
        String chave = PREFIXO_CHAVE + usuario;

        registro.registrar("HINCRBY", chave, produto.getId(), String.valueOf(request.getQuantidade()));
        long quantidade = hashes.hincrby(chave, produto.getId(), request.getQuantidade());
        if (quantidade <= 0) {
            registro.registrar("HDEL", chave, produto.getId());
            hashes.hdel(chave, produto.getId());
        }
        chaveService.expirar(chave, EXPIRACAO_SEGUNDOS);
        return registro.resultado(montarCarrinho(usuario));
    }

    public ResultadoDto<CarrinhoDto> removerItem(String usuario, String produtoId) {
        String chave = PREFIXO_CHAVE + usuario;
        registro.registrar("HDEL", chave, produtoId);
        hashes.hdel(chave, produtoId);
        return registro.resultado(montarCarrinho(usuario));
    }

    public ResultadoDto<RemocaoDto> esvaziar(String usuario) {
        String chave = PREFIXO_CHAVE + usuario;
        boolean removida = chaveService.remover(chave) > 0;
        return registro.resultado(new RemocaoDto(chave, removida));
    }

    public int popularExemplos() {
        String chave = PREFIXO_CHAVE + "ana";
        Map<String, String> itens = Map.of(ProdutoEnum.CAFE.getId(), "2", ProdutoEnum.CANECA.getId(), "1");
        registro.registrar("HSET", chave, ProdutoEnum.CAFE.getId(), "2", ProdutoEnum.CANECA.getId(), "1");
        hashes.hset(chave, itens);
        chaveService.expirar(chave, EXPIRACAO_SEGUNDOS);
        return 1;
    }

    private CarrinhoDto montarCarrinho(String usuario) {
        String chave = PREFIXO_CHAVE + usuario;
        registro.registrar("HGETALL", chave);
        Map<String, String> campos = hashes.hgetall(chave);
        long ttl = chaveService.ttl(chave);

        List<ItemCarrinhoDto> itens = campos.entrySet().stream()
                .map(campo -> montarItem(campo.getKey(), campo.getValue()))
                .sorted(Comparator.comparing(ItemCarrinhoDto::getNome))
                .toList();
        long quantidadeTotal = itens.stream().mapToLong(ItemCarrinhoDto::getQuantidade).sum();
        BigDecimal valorTotal = itens.stream().map(ItemCarrinhoDto::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CarrinhoDto(usuario, chave, itens, quantidadeTotal, valorTotal, ttl);
    }

    /** Campos criados "por fora" (ex.: pelo console) aparecem com preço zero. */
    private ItemCarrinhoDto montarItem(String produtoId, String valor) {
        long quantidade = paraNumero(valor);
        String nome = ProdutoEnum.buscar(produtoId).map(ProdutoEnum::getNome).orElse(produtoId);
        BigDecimal preco = ProdutoEnum.buscar(produtoId).map(ProdutoEnum::getPreco).orElse(BigDecimal.ZERO);
        return new ItemCarrinhoDto(produtoId, nome, preco, quantidade, preco.multiply(BigDecimal.valueOf(quantidade)));
    }

    private long paraNumero(String valor) {
        try {
            return Long.parseLong(valor);
        } catch (NumberFormatException excecao) {
            return 0;
        }
    }
}

package br.gov.mt.pjc.valkeylab.shared.valkey;

import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.keys.ExpireArgs;
import io.quarkus.redis.datasource.keys.KeyCommands;
import io.quarkus.redis.datasource.keys.KeyScanArgs;
import io.quarkus.redis.datasource.keys.KeyScanCursor;
import io.quarkus.redis.datasource.keys.RedisKeyNotFoundException;
import io.quarkus.redis.datasource.keys.RedisValueType;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Operações genéricas sobre chaves (grupo "keys" do Valkey), reaproveitadas por vários módulos.
 */
@ApplicationScoped
public class ChaveService {

    private static final int TAMANHO_LOTE_SCAN = 100;

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    private KeyCommands<String> chaves;

    @PostConstruct
    void inicializar() {
        chaves = redis.key();
    }

    /**
     * Lista chaves que casam com o padrão usando SCAN (iterativo, não bloqueia o servidor).
     *
     * <p>Nunca use {@code KEYS *} em produção: ele percorre o banco inteiro de uma vez e trava o
     * Valkey (que processa comandos em uma única thread) enquanto isso.
     */
    public List<String> listar(String padrao, int limite) {
        KeyScanCursor<String> cursor = chaves.scan(new KeyScanArgs().match(padrao).count(TAMANHO_LOTE_SCAN));
        Set<String> encontradas = new TreeSet<>();
        while (cursor.hasNext() && encontradas.size() < limite) {
            long posicao = Math.max(cursor.cursorId(), 0);
            registro.registrar("SCAN", String.valueOf(posicao), "MATCH", padrao, "COUNT",
                    String.valueOf(TAMANHO_LOTE_SCAN));
            encontradas.addAll(cursor.next());
        }
        return new ArrayList<>(encontradas).subList(0, Math.min(limite, encontradas.size()));
    }

    /** TTL em segundos: -1 = sem expiração, -2 = a chave não existe. */
    public long ttl(String chave) {
        registro.registrar("TTL", chave);
        try {
            return chaves.ttl(chave);
        } catch (RedisKeyNotFoundException excecao) {
            return -2;
        }
    }

    public String tipo(String chave) {
        registro.registrar("TYPE", chave);
        RedisValueType tipo = chaves.type(chave);
        return tipo.name().toLowerCase(Locale.ROOT);
    }

    public boolean existe(String chave) {
        registro.registrar("EXISTS", chave);
        return chaves.exists(chave);
    }

    public int remover(String... nomes) {
        if (nomes.length == 0) {
            return 0;
        }
        List<String> partes = new ArrayList<>();
        partes.add("DEL");
        partes.addAll(List.of(nomes));
        registro.registrar(partes);
        return chaves.del(nomes);
    }

    /**
     * UNLINK remove as chaves como o DEL, mas libera a memória em segundo plano — preferível
     * para apagar muitas chaves ou chaves muito grandes.
     */
    public int removerEmSegundoPlano(List<String> nomes) {
        if (nomes.isEmpty()) {
            return 0;
        }
        List<String> partes = new ArrayList<>();
        partes.add("UNLINK");
        partes.addAll(nomes);
        registro.registrar(partes);
        return chaves.unlink(nomes.toArray(String[]::new));
    }

    public boolean expirar(String chave, long segundos) {
        registro.registrar("EXPIRE", chave, String.valueOf(segundos));
        return chaves.expire(chave, segundos);
    }

    /** {@code EXPIRE ... NX}: só define o tempo de vida se a chave ainda não tiver um. */
    public boolean expirarSeSemTtl(String chave, long segundos) {
        registro.registrar("EXPIRE", chave, String.valueOf(segundos), "NX");
        return chaves.expire(chave, segundos, new ExpireArgs().nx());
    }
}

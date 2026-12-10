package br.gov.mt.pjc.valkeylab.features.explorador.services;

import br.gov.mt.pjc.valkeylab.features.explorador.dtos.ConsoleDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.util.ComandoUtils;
import br.gov.mt.pjc.valkeylab.shared.util.ErroValkeyUtils;
import br.gov.mt.pjc.valkeylab.shared.util.RespostaValkeyUtils;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Console no estilo {@code valkey-cli}: executa um comando livre e devolve a resposta convertida.
 *
 * <p>A aplicação usa um pool de conexões compartilhado, então alguns comandos são bloqueados:
 * os destrutivos (FLUSHALL...), os que mudam o estado da conexão (SELECT, MULTI, SUBSCRIBE...) e
 * os bloqueantes (BLPOP...), que travariam a conexão para as outras requisições.
 */
@ApplicationScoped
public class ConsoleService {

    private static final Set<String> DESTRUTIVOS = Set.of(
            "FLUSHALL", "FLUSHDB", "SHUTDOWN", "DEBUG", "SWAPDB", "MIGRATE", "MODULE", "ACL", "SAVE",
            "REPLICAOF", "SLAVEOF", "FAILOVER", "SYNC", "PSYNC", "CLUSTER");

    private static final Set<String> ESTADO_DA_CONEXAO = Set.of(
            "SELECT", "MULTI", "EXEC", "DISCARD", "WATCH", "UNWATCH", "AUTH", "HELLO", "RESET", "QUIT",
            "MONITOR", "SUBSCRIBE", "PSUBSCRIBE", "SSUBSCRIBE", "UNSUBSCRIBE", "PUNSUBSCRIBE", "SUNSUBSCRIBE");

    private static final Set<String> BLOQUEANTES = Set.of(
            "BLPOP", "BRPOP", "BLMOVE", "BRPOPLPUSH", "BLMPOP", "BZPOPMIN", "BZPOPMAX", "BZMPOP", "WAIT", "WAITAOF");

    private static final Set<String> SUBCOMANDOS_PERMITIDOS = Set.of(
            "CONFIG GET", "CLIENT LIST", "CLIENT INFO", "CLIENT ID", "CLIENT GETNAME");

    private static final Map<String, String> MENSAGENS = Map.of(
            "DESTRUTIVO", "O comando %s está bloqueado no laboratório por ser destrutivo ou administrativo.",
            "ESTADO", "O comando %s está bloqueado: ele mudaria o estado da conexão compartilhada do pool.",
            "BLOQUEANTE", "O comando %s está bloqueado: comandos bloqueantes travariam a conexão compartilhada.");

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    public ResultadoDto<ConsoleDto> executar(String linha) {
        List<String> partes = ComandoUtils.tokenizar(linha.trim());
        if (partes.isEmpty()) {
            throw new BadRequestException("Informe um comando");
        }
        String nome = partes.getFirst().toUpperCase(Locale.ROOT);
        List<String> argumentos = partes.subList(1, partes.size());
        validar(nome, argumentos);

        String comando = ComandoUtils.formatar(partes.toArray(String[]::new));
        registro.registrar(partes);
        try {
            Object resposta = RespostaValkeyUtils.converter(redis.execute(nome, argumentos.toArray(String[]::new)));
            return registro.resultado(new ConsoleDto(comando, resposta, null));
        } catch (RuntimeException excecao) {
            Optional<String> erro = ErroValkeyUtils.mensagemDoServidor(excecao);
            if (erro.isEmpty()) {
                throw excecao;
            }
            return registro.resultado(new ConsoleDto(comando, null, erro.get()));
        }
    }

    private void validar(String nome, List<String> argumentos) {
        String subcomando = argumentos.isEmpty() ? nome : nome + " " + argumentos.getFirst().toUpperCase(Locale.ROOT);
        if (nome.equals("CONFIG") || nome.equals("CLIENT")) {
            if (!SUBCOMANDOS_PERMITIDOS.contains(subcomando)) {
                throw new BadRequestException(MENSAGENS.get("DESTRUTIVO").formatted(subcomando)
                        + " Permitidos: " + String.join(", ", SUBCOMANDOS_PERMITIDOS.stream().sorted().toList()) + ".");
            }
            return;
        }
        if (DESTRUTIVOS.contains(nome)) {
            throw new BadRequestException(MENSAGENS.get("DESTRUTIVO").formatted(nome));
        }
        if (ESTADO_DA_CONEXAO.contains(nome)) {
            throw new BadRequestException(MENSAGENS.get("ESTADO").formatted(nome));
        }
        boolean leituraBloqueante = (nome.equals("XREAD") || nome.equals("XREADGROUP"))
                && argumentos.stream().anyMatch(argumento -> argumento.equalsIgnoreCase("BLOCK"));
        if (BLOQUEANTES.contains(nome) || leituraBloqueante) {
            throw new BadRequestException(MENSAGENS.get("BLOQUEANTE").formatted(nome));
        }
    }
}

package br.gov.mt.pjc.valkeylab.features.ratelimit.services;

import br.gov.mt.pjc.valkeylab.features.ratelimit.dtos.RateLimitDto;
import br.gov.mt.pjc.valkeylab.features.ratelimit.dtos.RateLimitRequestDto;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.value.ValueCommands;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Rate limiting com janela fixa ("fixed window"):
 * <ol>
 *   <li>{@code INCR} conta a requisição (cria a chave com 1 se não existir);</li>
 *   <li>{@code EXPIRE ... NX} define a duração da janela só na primeira requisição;</li>
 *   <li>quando a chave expira, a contagem recomeça do zero.</li>
 * </ol>
 * O {@code NX} evita um bug clássico: se a aplicação cair entre o INCR e o EXPIRE, a próxima
 * requisição ainda define o TTL — sem ele, a chave poderia ficar "eterna" e bloquear o usuário.
 */
@ApplicationScoped
public class RateLimitService {

    private static final String PREFIXO_CHAVE = Chaves.PREFIXO + "ratelimit:";

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    private ValueCommands<String, String> valores;

    @PostConstruct
    void inicializar() {
        valores = redis.value(String.class);
    }

    public ResultadoDto<RateLimitDto> registrarRequisicao(RateLimitRequestDto request) {
        String chave = PREFIXO_CHAVE + request.getUsuario();

        registro.registrar("INCR", chave);
        long contagem = valores.incr(chave);
        chaveService.expirarSeSemTtl(chave, request.getJanelaSegundos());
        long ttl = chaveService.ttl(chave);

        boolean permitido = contagem <= request.getLimite();
        long restantes = Math.max(0, request.getLimite() - contagem);
        return registro.resultado(new RateLimitDto(
                request.getUsuario(), chave, permitido, contagem, request.getLimite(), restantes, ttl));
    }
}

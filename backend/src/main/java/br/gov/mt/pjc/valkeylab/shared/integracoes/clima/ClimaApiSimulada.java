package br.gov.mt.pjc.valkeylab.shared.integracoes.clima;

import br.gov.mt.pjc.valkeylab.features.cache.dtos.ClimaDto;
import br.gov.mt.pjc.valkeylab.features.cache.enums.CidadeEnum;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Simula uma API externa de clima lenta (ex.: um serviço de terceiros sobrecarregado).
 * É o "banco de dados caro" que o cache no Valkey vai proteger.
 */
@ApplicationScoped
public class ClimaApiSimulada {

    private static final List<String> CONDICOES =
            List.of("Ensolarado", "Parcialmente nublado", "Nublado", "Chuva fraca", "Pancadas de chuva", "Tempestade");

    @ConfigProperty(name = "lab.clima.latencia-ms", defaultValue = "1500")
    long latenciaMs;

    public ClimaDto consultar(CidadeEnum cidade) {
        simularLatencia();
        ThreadLocalRandom aleatorio = ThreadLocalRandom.current();
        double temperatura = Math.round((cidade.getTemperaturaMedia() + aleatorio.nextDouble(-4, 4)) * 10) / 10.0;
        return new ClimaDto(
                cidade.getId(),
                cidade.getNome(),
                temperatura,
                CONDICOES.get(aleatorio.nextInt(CONDICOES.size())),
                aleatorio.nextInt(35, 95),
                LocalDateTime.now());
    }

    private void simularLatencia() {
        try {
            Thread.sleep(latenciaMs);
        } catch (InterruptedException excecao) {
            Thread.currentThread().interrupt();
        }
    }
}

package br.gov.mt.pjc.valkeylab.core.config;

import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import jakarta.inject.Inject;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/**
 * Marca o início de cada requisição para que {@code duracaoMs} meça a requisição inteira.
 */
public class FiltroCronometro {

    @Inject
    RegistroComandos registroComandos;

    @ServerRequestFilter
    public void iniciarCronometro() {
        registroComandos.iniciar();
    }
}

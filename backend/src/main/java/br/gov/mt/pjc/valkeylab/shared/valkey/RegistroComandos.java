package br.gov.mt.pjc.valkeylab.shared.valkey;

import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.util.ComandoUtils;
import jakarta.enterprise.context.RequestScoped;

import java.util.ArrayList;
import java.util.List;

/**
 * Guarda, durante uma requisição HTTP, os comandos enviados ao Valkey.
 *
 * <p>É o coração didático do laboratório: os services chamam {@link #registrar(String...)} ao lado
 * de cada chamada ao cliente Valkey, e o envelope {@link ResultadoDto} devolve a lista ao frontend.
 */
@RequestScoped
public class RegistroComandos {

    private final List<String> comandos = new ArrayList<>();
    private long inicioNanos = System.nanoTime();

    /** Reinicia o cronômetro; chamado por um filtro no início de cada requisição. */
    public void iniciar() {
        inicioNanos = System.nanoTime();
    }

    public void registrar(String... partes) {
        comandos.add(ComandoUtils.formatar(partes));
    }

    public void registrar(List<String> partes) {
        registrar(partes.toArray(String[]::new));
    }

    public <T> ResultadoDto<T> resultado(T dados) {
        double duracaoMs = Math.round((System.nanoTime() - inicioNanos) / 100_000.0) / 10.0;
        return new ResultadoDto<>(dados, List.copyOf(comandos), duracaoMs);
    }
}

package br.gov.mt.pjc.valkeylab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InfoServidorDto {
    private String versao;
    private String modo;
    private int porta;
    private long uptimeSegundos;
    private long clientesConectados;
    private String memoriaUsada;
    private String memoriaMaxima;
    private String politicaDespejo;
    private long totalChaves;
    private long chavesLab;
    private long comandosProcessados;
    private boolean persistenciaAof;
}

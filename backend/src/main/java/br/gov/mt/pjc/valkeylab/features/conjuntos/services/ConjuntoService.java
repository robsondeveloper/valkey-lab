package br.gov.mt.pjc.valkeylab.features.conjuntos.services;

import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.CursoDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.MembroConjuntoDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.OperacaoConjuntoDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.enums.OperacaoConjuntoEnum;
import br.gov.mt.pjc.valkeylab.shared.constants.Chaves;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import br.gov.mt.pjc.valkeylab.shared.valkey.ChaveService;
import br.gov.mt.pjc.valkeylab.shared.valkey.RegistroComandos;
import io.quarkus.redis.datasource.RedisDataSource;
import io.quarkus.redis.datasource.set.SetCommands;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Set: coleção sem ordem e sem repetição. Adicionar um aluno que já existe não duplica nada —
 * por isso Sets são ótimos para "quem já visitou", "tags", "seguidores"...
 *
 * <p>O grande trunfo são as operações de conjunto feitas no próprio servidor:
 * {@code SINTER} (interseção), {@code SUNION} (união) e {@code SDIFF} (diferença).
 */
@ApplicationScoped
public class ConjuntoService {

    private static final String PREFIXO_CHAVE = Chaves.PREFIXO + "curso:";

    @Inject
    RedisDataSource redis;

    @Inject
    RegistroComandos registro;

    @Inject
    ChaveService chaveService;

    private SetCommands<String, String> conjuntos;

    @PostConstruct
    void inicializar() {
        conjuntos = redis.set(String.class);
    }

    public ResultadoDto<List<CursoDto>> listarCursos() {
        List<CursoDto> cursos = new ArrayList<>();
        for (String chave : chaveService.listar(PREFIXO_CHAVE + "*", 50)) {
            registro.registrar("SMEMBERS", chave);
            List<String> alunos = ordenar(conjuntos.smembers(chave));
            cursos.add(new CursoDto(chave.substring(PREFIXO_CHAVE.length()), chave, alunos, alunos.size()));
        }
        return registro.resultado(cursos);
    }

    public ResultadoDto<MembroConjuntoDto> adicionarAluno(String curso, String aluno) {
        String chave = PREFIXO_CHAVE + curso;
        registro.registrar("SADD", chave, aluno);
        boolean adicionado = conjuntos.sadd(chave, aluno) > 0;
        return registro.resultado(new MembroConjuntoDto(curso, aluno, adicionado, contar(chave)));
    }

    public ResultadoDto<MembroConjuntoDto> removerAluno(String curso, String aluno) {
        String chave = PREFIXO_CHAVE + curso;
        registro.registrar("SREM", chave, aluno);
        boolean removido = conjuntos.srem(chave, aluno) > 0;
        return registro.resultado(new MembroConjuntoDto(curso, aluno, removido, contar(chave)));
    }

    public ResultadoDto<OperacaoConjuntoDto> operar(OperacaoConjuntoEnum tipo, List<String> cursos) {
        if (tipo == null) {
            throw new BadRequestException("Informe o tipo: INTERSECAO, UNIAO ou DIFERENCA");
        }
        if (cursos == null || cursos.size() < 2) {
            throw new BadRequestException("Informe pelo menos 2 cursos");
        }
        if (cursos.stream().anyMatch(curso -> !curso.matches(Padroes.IDENTIFICADOR))) {
            throw new BadRequestException("Nome de curso inválido. " + Padroes.MENSAGEM_IDENTIFICADOR);
        }
        String[] chaves = cursos.stream().map(curso -> PREFIXO_CHAVE + curso).toArray(String[]::new);
        List<String> comando = new ArrayList<>();
        comando.add(tipo.getComando());
        comando.addAll(List.of(chaves));
        registro.registrar(comando);

        Set<String> resultado = switch (tipo) {
            case INTERSECAO -> conjuntos.sinter(chaves);
            case UNIAO -> conjuntos.sunion(chaves);
            case DIFERENCA -> conjuntos.sdiff(chaves);
        };
        return registro.resultado(new OperacaoConjuntoDto(tipo.name(), tipo.getComando(), cursos, ordenar(resultado)));
    }

    public int popularExemplos() {
        Map<String, List<String>> exemplos = new LinkedHashMap<>();
        exemplos.put("java", List.of("ana", "bruno", "carla", "diego"));
        exemplos.put("angular", List.of("ana", "carla", "eduarda", "fabio"));
        exemplos.put("valkey", List.of("ana", "bruno", "eduarda", "gabriel"));
        exemplos.forEach((curso, alunos) -> {
            String chave = PREFIXO_CHAVE + curso;
            List<String> comando = new ArrayList<>(List.of("SADD", chave));
            comando.addAll(alunos);
            registro.registrar(comando);
            conjuntos.sadd(chave, alunos.toArray(String[]::new));
        });
        return exemplos.size();
    }

    private long contar(String chave) {
        registro.registrar("SCARD", chave);
        return conjuntos.scard(chave);
    }

    private List<String> ordenar(Set<String> valores) {
        return valores.stream().sorted().toList();
    }
}

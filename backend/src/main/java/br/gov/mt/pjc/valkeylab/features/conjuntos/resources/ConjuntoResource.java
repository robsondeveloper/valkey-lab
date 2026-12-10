package br.gov.mt.pjc.valkeylab.features.conjuntos.resources;

import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.AlunoRequestDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.CursoDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.MembroConjuntoDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.dtos.OperacaoConjuntoDto;
import br.gov.mt.pjc.valkeylab.features.conjuntos.enums.OperacaoConjuntoEnum;
import br.gov.mt.pjc.valkeylab.features.conjuntos.services.ConjuntoService;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/conjuntos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Conjuntos (Set)", description = "Alunos por curso com SADD, SREM, SINTER, SUNION e SDIFF")
public class ConjuntoResource {

    @Inject
    ConjuntoService service;

    @GET
    @Path("/cursos")
    @Operation(summary = "Listar cursos e alunos (SCAN + SMEMBERS)")
    public ResultadoDto<List<CursoDto>> listarCursos() {
        return service.listarCursos();
    }

    @POST
    @Path("/cursos/{curso}/alunos")
    @Operation(summary = "Inscrever aluno no curso (SADD)")
    public ResultadoDto<MembroConjuntoDto> adicionarAluno(
            @Parameter(description = "Curso", example = "java")
            @PathParam("curso") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String curso,
            @RequestBody @Valid AlunoRequestDto request) {
        return service.adicionarAluno(curso, request.getAluno());
    }

    @DELETE
    @Path("/cursos/{curso}/alunos/{aluno}")
    @Operation(summary = "Remover aluno do curso (SREM)")
    public ResultadoDto<MembroConjuntoDto> removerAluno(
            @Parameter(description = "Curso", example = "java")
            @PathParam("curso") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String curso,
            @Parameter(description = "Aluno", example = "ana")
            @PathParam("aluno") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String aluno) {
        return service.removerAluno(curso, aluno);
    }

    @GET
    @Path("/operacoes")
    @Operation(summary = "Interseção, união ou diferença entre cursos (SINTER / SUNION / SDIFF)")
    public ResultadoDto<OperacaoConjuntoDto> operar(
            @Parameter(description = "Tipo da operação", example = "INTERSECAO") @QueryParam("tipo") OperacaoConjuntoEnum tipo,
            @Parameter(description = "Cursos (repita o parâmetro)", example = "java") @QueryParam("cursos") List<String> cursos) {
        return service.operar(tipo, cursos);
    }
}

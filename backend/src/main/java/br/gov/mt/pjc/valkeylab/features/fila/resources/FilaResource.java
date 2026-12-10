package br.gov.mt.pjc.valkeylab.features.fila.resources;

import br.gov.mt.pjc.valkeylab.features.fila.dtos.FilaDto;
import br.gov.mt.pjc.valkeylab.features.fila.dtos.TarefaDto;
import br.gov.mt.pjc.valkeylab.features.fila.dtos.TarefaRequestDto;
import br.gov.mt.pjc.valkeylab.features.fila.services.FilaService;
import br.gov.mt.pjc.valkeylab.shared.dtos.LimpezaDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/filas")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Fila (List)", description = "Fila de tarefas FIFO com LPUSH/RPUSH e LMOVE")
public class FilaResource {

    @Inject
    FilaService service;

    @GET
    @Operation(summary = "Ver tarefas pendentes e concluídas (LRANGE, LLEN)")
    public ResultadoDto<FilaDto> listar() {
        return service.listar();
    }

    @POST
    @Path("/tarefas")
    @Consumes(MediaType.APPLICATION_JSON)
    @Operation(summary = "Enfileirar tarefa (LPUSH; urgente: RPUSH)")
    public ResultadoDto<TarefaDto> enfileirar(@RequestBody @Valid TarefaRequestDto request) {
        return service.enfileirar(request);
    }

    @POST
    @Path("/processamentos")
    @Operation(summary = "Processar a próxima tarefa (LMOVE pendentes → concluídas)")
    public ResultadoDto<TarefaDto> processarProxima() {
        return service.processarProxima();
    }

    @DELETE
    @Operation(summary = "Esvaziar a fila (DEL)")
    public ResultadoDto<LimpezaDto> limpar() {
        return service.limpar();
    }
}

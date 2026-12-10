package br.gov.mt.pjc.valkeylab.features.sistema.resources;

import br.gov.mt.pjc.valkeylab.features.sistema.dtos.ExemplosDto;
import br.gov.mt.pjc.valkeylab.features.sistema.dtos.InfoServidorDto;
import br.gov.mt.pjc.valkeylab.features.sistema.dtos.PingDto;
import br.gov.mt.pjc.valkeylab.features.sistema.services.SistemaService;
import br.gov.mt.pjc.valkeylab.shared.dtos.LimpezaDto;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/sistema")
@Produces(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Sistema", description = "Informações do servidor, dados de exemplo e limpeza do laboratório")
public class SistemaResource {

    @Inject
    SistemaService service;

    @GET
    @Path("/info")
    @Operation(summary = "Informações do servidor (INFO + DBSIZE)")
    public ResultadoDto<InfoServidorDto> buscarInfo() {
        return service.buscarInfo();
    }

    @GET
    @Path("/ping")
    @Operation(summary = "Testar a conexão (PING)")
    public ResultadoDto<PingDto> ping() {
        return service.ping();
    }

    @POST
    @Path("/exemplos")
    @Operation(summary = "Popular dados de exemplo em todos os módulos")
    public ResultadoDto<ExemplosDto> popularExemplos() {
        return service.popularExemplos();
    }

    @DELETE
    @Path("/dados")
    @Operation(summary = "Apagar todas as chaves lab:* (SCAN + UNLINK)")
    public ResultadoDto<LimpezaDto> limparLaboratorio() {
        return service.limparLaboratorio();
    }
}

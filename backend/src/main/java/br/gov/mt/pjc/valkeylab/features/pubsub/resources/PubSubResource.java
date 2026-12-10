package br.gov.mt.pjc.valkeylab.features.pubsub.resources;

import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.CanalDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.MensagemChatDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.MensagemRequestDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.dtos.PublicacaoDto;
import br.gov.mt.pjc.valkeylab.features.pubsub.services.PubSubService;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import br.gov.mt.pjc.valkeylab.shared.dtos.ResultadoDto;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestStreamElementType;

import java.util.List;

@Path("/pubsub")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Pub/Sub", description = "Chat em tempo real com PUBLISH/SUBSCRIBE entregue ao navegador via SSE")
public class PubSubResource {

    @Inject
    PubSubService service;

    @POST
    @Path("/mensagens")
    @Operation(summary = "Publicar mensagem num canal (PUBLISH)")
    public ResultadoDto<PublicacaoDto> publicar(@RequestBody @Valid MensagemRequestDto request) {
        return service.publicar(request);
    }

    @GET
    @Path("/canais/{canal}/mensagens")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    @Operation(summary = "Assinar um canal (SUBSCRIBE) — fluxo Server-Sent Events")
    public Multi<MensagemChatDto> assinar(
            @Parameter(description = "Canal", example = "geral")
            @PathParam("canal") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String canal) {
        return service.assinar(canal);
    }

    @GET
    @Path("/canais")
    @Operation(summary = "Canais ativos e número de inscritos (PUBSUB CHANNELS / NUMSUB)")
    public ResultadoDto<List<CanalDto>> listarCanais() {
        return service.listarCanais();
    }
}

package br.gov.mt.pjc.valkeylab.features.carrinho.resources;

import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.CarrinhoDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.ItemCarrinhoRequestDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.dtos.ProdutoDto;
import br.gov.mt.pjc.valkeylab.features.carrinho.services.CarrinhoService;
import br.gov.mt.pjc.valkeylab.shared.constants.Padroes;
import br.gov.mt.pjc.valkeylab.shared.dtos.RemocaoDto;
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
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.parameters.RequestBody;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

import java.util.List;

@Path("/carrinhos")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@ApplicationScoped
@Tag(name = "Carrinho (Hash)", description = "Carrinho de compras guardado em um Hash por usuário")
public class CarrinhoResource {

    @Inject
    CarrinhoService service;

    @GET
    @Path("/produtos")
    @Operation(summary = "Listar o catálogo de produtos")
    public List<ProdutoDto> listarProdutos() {
        return service.listarProdutos();
    }

    @GET
    @Path("/{usuario}")
    @Operation(summary = "Buscar o carrinho de um usuário (HGETALL)")
    public ResultadoDto<CarrinhoDto> buscar(
            @Parameter(description = "Usuário dono do carrinho", example = "ana")
            @PathParam("usuario") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String usuario) {
        return service.buscar(usuario);
    }

    @POST
    @Path("/{usuario}/itens")
    @Operation(summary = "Adicionar ou tirar unidades de um produto (HINCRBY)")
    public ResultadoDto<CarrinhoDto> adicionarItem(
            @Parameter(description = "Usuário dono do carrinho", example = "ana")
            @PathParam("usuario") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String usuario,
            @RequestBody @Valid ItemCarrinhoRequestDto request) {
        return service.adicionarItem(usuario, request);
    }

    @DELETE
    @Path("/{usuario}/itens/{produtoId}")
    @Operation(summary = "Remover um produto do carrinho (HDEL)")
    public ResultadoDto<CarrinhoDto> removerItem(
            @Parameter(description = "Usuário dono do carrinho", example = "ana")
            @PathParam("usuario") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String usuario,
            @Parameter(description = "Produto", example = "cafe") @PathParam("produtoId") String produtoId) {
        return service.removerItem(usuario, produtoId);
    }

    @DELETE
    @Path("/{usuario}")
    @Operation(summary = "Esvaziar o carrinho (DEL)")
    public ResultadoDto<RemocaoDto> esvaziar(
            @Parameter(description = "Usuário dono do carrinho", example = "ana")
            @PathParam("usuario") @Pattern(regexp = Padroes.IDENTIFICADOR, message = Padroes.MENSAGEM_IDENTIFICADOR) String usuario) {
        return service.esvaziar(usuario);
    }
}

package br.gov.mt.pjc.valkeylab.features.carrinho.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;

@QuarkusTest
class CarrinhoResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveManterCarrinhoEmHash() {
        given().when().get("/api/carrinhos/produtos").then().statusCode(200).body("id", hasItem("cafe"));

        given().contentType(JSON).body("""
                {"produtoId": "cafe", "quantidade": 2}
                """).when().post("/api/carrinhos/ana/itens").then()
                .statusCode(200)
                .body("dados.itens", hasSize(1))
                .body("dados.quantidadeTotal", equalTo(2))
                .body("dados.valorTotal", equalTo(69.8f))
                .body("dados.ttlRestante", greaterThan(0))
                .body("comandos", hasItem("HINCRBY lab:carrinho:ana cafe 2"));

        given().contentType(JSON).body("""
                {"produtoId": "caneca", "quantidade": 1}
                """).when().post("/api/carrinhos/ana/itens").then().statusCode(200).body("dados.itens", hasSize(2));

        // tirar todas as unidades remove o campo (HDEL)
        given().contentType(JSON).body("""
                {"produtoId": "cafe", "quantidade": -2}
                """).when().post("/api/carrinhos/ana/itens").then()
                .statusCode(200)
                .body("dados.itens", hasSize(1))
                .body("comandos", hasItem("HDEL lab:carrinho:ana cafe"));

        given().when().delete("/api/carrinhos/ana/itens/caneca").then().statusCode(200).body("dados.itens", hasSize(0));

        given().contentType(JSON).body("""
                {"produtoId": "inexistente", "quantidade": 1}
                """).when().post("/api/carrinhos/ana/itens").then().statusCode(404);

        given().when().get("/api/carrinhos/ana").then().statusCode(200).body("dados.ttlRestante", equalTo(-2));
    }
}

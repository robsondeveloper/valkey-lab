package br.gov.mt.pjc.valkeylab.features.contadores.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

@QuarkusTest
class ContadorResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveIncrementarEDecrementarAtomicamente() {
        given().when().post("/api/contadores/visitas/incrementar").then()
                .statusCode(200)
                .body("dados.valor", equalTo(1))
                .body("comandos", contains("INCR lab:contador:visitas"));

        given().when().post("/api/contadores/visitas/incrementar?passo=10").then()
                .statusCode(200)
                .body("dados.valor", equalTo(11))
                .body("comandos", contains("INCRBY lab:contador:visitas 10"));

        given().when().post("/api/contadores/visitas/decrementar").then()
                .statusCode(200)
                .body("dados.valor", equalTo(10));

        given().when().get("/api/contadores").then()
                .statusCode(200)
                .body("dados", hasSize(1))
                .body("dados[0].nome", equalTo("visitas"));

        given().when().delete("/api/contadores/visitas").then().statusCode(200).body("dados.removida", equalTo(true));
        given().when().post("/api/contadores/NOME_INVALIDO/incrementar").then().statusCode(400);
    }
}

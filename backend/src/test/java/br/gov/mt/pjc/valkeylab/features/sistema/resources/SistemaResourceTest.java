package br.gov.mt.pjc.valkeylab.features.sistema.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.notNullValue;

@QuarkusTest
class SistemaResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void devePopularELimparOLaboratorio() {
        given().when().get("/api/sistema/ping").then()
                .statusCode(200)
                .body("dados.resposta", equalTo("PONG"))
                .body("comandos", contains("PING"));

        given().when().post("/api/sistema/exemplos").then()
                .statusCode(200)
                .body("dados.chavesCriadas", equalTo(10));

        given().when().get("/api/sistema/info").then()
                .statusCode(200)
                .body("dados.versao", notNullValue())
                .body("dados.chavesLab", equalTo(10));

        given().when().delete("/api/sistema/dados").then()
                .statusCode(200)
                .body("dados.chavesRemovidas", greaterThan(9));

        given().when().get("/api/sistema/info").then().statusCode(200).body("dados.chavesLab", equalTo(0));
    }
}

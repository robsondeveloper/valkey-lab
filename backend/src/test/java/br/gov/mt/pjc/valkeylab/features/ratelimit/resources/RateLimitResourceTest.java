package br.gov.mt.pjc.valkeylab.features.ratelimit.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThanOrEqualTo;

@QuarkusTest
class RateLimitResourceTest {

    private static final String REQUISICAO = """
            {"usuario": "ana", "limite": 2, "janelaSegundos": 30}
            """;

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveBloquearQuandoExcedeOLimiteDaJanela() {
        given().contentType(JSON).body(REQUISICAO).when().post("/api/rate-limit/requisicoes").then()
                .statusCode(200)
                .body("dados.permitido", equalTo(true))
                .body("dados.restantes", equalTo(1))
                .body("comandos", contains("INCR lab:ratelimit:ana", "EXPIRE lab:ratelimit:ana 30 NX", "TTL lab:ratelimit:ana"));

        given().contentType(JSON).body(REQUISICAO).when().post("/api/rate-limit/requisicoes").then()
                .statusCode(200)
                .body("dados.contagem", equalTo(2));

        given().contentType(JSON).body(REQUISICAO).when().post("/api/rate-limit/requisicoes").then()
                .statusCode(429)
                .body("dados.permitido", equalTo(false))
                .body("dados.restantes", equalTo(0))
                .body("dados.ttlRestante", lessThanOrEqualTo(30));

        given().contentType(JSON).body("""
                {"usuario": "ana", "limite": 0, "janelaSegundos": 30}
                """).when().post("/api/rate-limit/requisicoes").then().statusCode(400);
    }
}

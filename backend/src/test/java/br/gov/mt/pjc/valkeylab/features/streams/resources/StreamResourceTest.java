package br.gov.mt.pjc.valkeylab.features.streams.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class StreamResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveDistribuirEventosEntreConsumidoresDoGrupo() {
        produzir("Ana");
        produzir("Bruno");
        produzir("Carla");

        given().when().get("/api/streams/eventos?quantidade=2").then()
                .statusCode(200)
                .body("dados.tamanho", equalTo(3))
                .body("dados.eventos.campos.cliente", contains("Carla", "Bruno"));

        // 1ª leitura do grupo: NOGROUP → XGROUP CREATE ... MKSTREAM → nova leitura
        List<String> ids = given().contentType(JSON).body("""
                        {"consumidor": "worker-1", "quantidade": 2}
                        """).when().post("/api/streams/grupos/faturamento/leituras").then()
                .statusCode(200)
                .body("dados", hasSize(2))
                .body("comandos", hasItem(startsWith("XGROUP CREATE lab:stream:pedidos faturamento 0")))
                .extract().path("dados.id");

        given().contentType(JSON).body("""
                {"consumidor": "worker-2", "quantidade": 5}
                """).when().post("/api/streams/grupos/faturamento/leituras").then()
                .statusCode(200)
                .body("dados.campos.cliente", contains("Carla"));

        given().when().get("/api/streams/grupos/faturamento/pendentes").then().statusCode(200).body("dados", hasSize(3));

        given().contentType(JSON).body("""
                {"ids": ["%s", "%s"]}
                """.formatted(ids.get(0), ids.get(1))).when().post("/api/streams/grupos/faturamento/confirmacoes").then()
                .statusCode(200)
                .body("dados.confirmados", equalTo(2));

        given().when().get("/api/streams/grupos").then()
                .statusCode(200)
                .body("dados[0].nome", equalTo("faturamento"))
                .body("dados[0].consumidores", equalTo(2))
                .body("dados[0].pendentes", equalTo(1));

        // outro grupo recebe todos os eventos de novo, desde o início
        given().contentType(JSON).body("""
                {"consumidor": "worker-1", "quantidade": 10}
                """).when().post("/api/streams/grupos/estoque/leituras").then().statusCode(200).body("dados", hasSize(3));
    }

    private void produzir(String cliente) {
        given().contentType(JSON).body("""
                {"cliente": "%s", "produto": "Caneca", "valor": 49.9}
                """.formatted(cliente)).when().post("/api/streams/eventos").then()
                .statusCode(200)
                .body("dados.campos.cliente", equalTo(cliente));
    }
}

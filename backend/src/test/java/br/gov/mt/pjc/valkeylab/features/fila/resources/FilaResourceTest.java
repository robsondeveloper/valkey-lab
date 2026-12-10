package br.gov.mt.pjc.valkeylab.features.fila.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class FilaResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveProcessarEmOrdemFifoComUrgenciaNaFrente() {
        enfileirar("primeira", false);
        enfileirar("segunda", false);
        given().contentType(JSON).body("""
                {"descricao": "urgente", "urgente": true}
                """).when().post("/api/filas/tarefas").then()
                .statusCode(200)
                .body("comandos[0]", startsWith("RPUSH lab:fila:pendentes"));

        // LRANGE 0 -1: índice 0 = LEFT; o último (RIGHT) é o próximo a sair
        given().when().get("/api/filas").then()
                .statusCode(200)
                .body("dados.pendentes.descricao", contains("segunda", "primeira", "urgente"))
                .body("dados.totalPendentes", equalTo(3));

        processar("urgente");
        processar("primeira");
        processar("segunda");

        given().when().post("/api/filas/processamentos").then().statusCode(200).body("dados", nullValue());
        given().when().get("/api/filas").then()
                .statusCode(200)
                .body("dados.concluidas.descricao", contains("segunda", "primeira", "urgente"));
    }

    private void enfileirar(String descricao, boolean urgente) {
        given().contentType(JSON).body("""
                {"descricao": "%s", "urgente": %s}
                """.formatted(descricao, urgente)).when().post("/api/filas/tarefas").then().statusCode(200);
    }

    private void processar(String descricaoEsperada) {
        given().when().post("/api/filas/processamentos").then()
                .statusCode(200)
                .body("dados.descricao", equalTo(descricaoEsperada))
                .body("comandos[0]", equalTo("LMOVE lab:fila:pendentes lab:fila:concluidas RIGHT LEFT"));
    }
}

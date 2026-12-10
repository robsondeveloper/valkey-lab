package br.gov.mt.pjc.valkeylab.features.conjuntos.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

@QuarkusTest
class ConjuntoResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/v1/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveFazerOperacoesDeConjunto() {
        inscrever("java", "ana", true);
        inscrever("java", "bruno", true);
        inscrever("java", "ana", false); // Set não repete membros
        inscrever("angular", "ana", true);
        inscrever("angular", "carla", true);

        given().when().get("/v1/conjuntos/operacoes?tipo=INTERSECAO&cursos=java&cursos=angular").then()
                .statusCode(200)
                .body("dados.resultado", contains("ana"))
                .body("comandos", contains("SINTER lab:curso:java lab:curso:angular"));
        given().when().get("/v1/conjuntos/operacoes?tipo=UNIAO&cursos=java&cursos=angular").then()
                .statusCode(200)
                .body("dados.resultado", contains("ana", "bruno", "carla"));
        given().when().get("/v1/conjuntos/operacoes?tipo=DIFERENCA&cursos=java&cursos=angular").then()
                .statusCode(200)
                .body("dados.resultado", contains("bruno"));
        given().when().get("/v1/conjuntos/operacoes?tipo=UNIAO&cursos=java").then().statusCode(400);

        given().when().delete("/v1/conjuntos/cursos/java/alunos/ana").then()
                .statusCode(200)
                .body("dados.alterado", equalTo(true))
                .body("dados.total", equalTo(1));

        given().when().get("/v1/conjuntos/cursos").then().statusCode(200).body("dados", hasSize(2));
    }

    private void inscrever(String curso, String aluno, boolean esperaAlterar) {
        given().contentType(JSON).body("""
                {"aluno": "%s"}
                """.formatted(aluno)).when().post("/v1/conjuntos/cursos/" + curso + "/alunos").then()
                .statusCode(200)
                .body("dados.alterado", equalTo(esperaAlterar));
    }
}

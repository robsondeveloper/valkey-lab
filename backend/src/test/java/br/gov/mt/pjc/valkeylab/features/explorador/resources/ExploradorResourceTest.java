package br.gov.mt.pjc.valkeylab.features.explorador.resources;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class ExploradorResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveExplorarChavesEExecutarComandos() {
        console("SET lab:teste 'olá mundo' EX 120").body("dados.resposta", equalTo("OK"));
        console("RPUSH lab:lista a b c").body("dados.resposta", equalTo(3));
        console("GET lab:teste").body("dados.resposta", equalTo("olá mundo"));
        console("LPOP lab:teste").body("dados.erro", startsWith("WRONGTYPE"));
        console("COMANDOINEXISTENTE").body("dados.erro", startsWith("ERR unknown command"));

        given().contentType(JSON).body("""
                {"comando": "FLUSHALL"}
                """).when().post("/api/explorador/console").then().statusCode(400);
        given().contentType(JSON).body("""
                {"comando": "SUBSCRIBE canal"}
                """).when().post("/api/explorador/console").then().statusCode(400);

        given().when().get("/api/explorador/chaves?padrao=lab:*").then()
                .statusCode(200)
                .body("dados.chave", contains("lab:lista", "lab:teste"))
                .body("dados.tipo", contains("list", "string"));

        given().when().get("/api/explorador/valor?chave=lab:lista").then()
                .statusCode(200)
                .body("dados.tipo", equalTo("list"))
                .body("dados.ttl", equalTo(-1))
                .body("dados.valor", contains("a", "b", "c"))
                .body("comandos", hasItem("LRANGE lab:lista 0 99"));

        given().when().delete("/api/explorador/chaves?chave=lab:lista").then().statusCode(200).body("dados.removida", equalTo(true));
        given().when().get("/api/explorador/valor?chave=lab:lista").then().statusCode(404);
        console("GET lab:inexistente").body("dados.resposta", nullValue());
    }

    private ValidatableResponse console(String comando) {
        return given().contentType(JSON).body("{\"comando\": \"" + comando + "\"}")
                .when().post("/api/explorador/console").then().statusCode(200);
    }
}

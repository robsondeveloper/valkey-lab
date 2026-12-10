package br.gov.mt.pjc.valkeylab.features.ranking.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class RankingResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveManterRankingOrdenado() {
        pontuar("ana", 100);
        pontuar("bruno", 300);
        pontuar("carla", 200);

        given().contentType(JSON).body("""
                {"jogador": "ana", "pontos": 250}
                """).when().post("/api/ranking/pontuacoes").then()
                .statusCode(200)
                .body("dados.pontos", equalTo(350))
                .body("dados.posicao", equalTo(1))
                .body("comandos", contains("ZINCRBY lab:ranking 250 ana", "ZREVRANK lab:ranking ana"));

        given().when().get("/api/ranking?top=3").then()
                .statusCode(200)
                .body("dados.jogadores.jogador", contains("ana", "bruno", "carla"))
                .body("dados.totalJogadores", equalTo(3));

        given().when().get("/api/ranking/faixa?min=150&max=320").then()
                .statusCode(200)
                .body("dados.jogador", contains("carla", "bruno"));

        given().when().get("/api/ranking/jogadores/carla").then().statusCode(200).body("dados.posicao", equalTo(3));
        given().when().delete("/api/ranking/jogadores/carla").then().statusCode(200).body("dados.removida", equalTo(true));
        given().when().get("/api/ranking/jogadores/carla").then().statusCode(404);
        given().contentType(JSON).body("""
                {"jogador": "ana", "pontos": 0}
                """).when().post("/api/ranking/pontuacoes").then().statusCode(400);
    }

    private void pontuar(String jogador, long pontos) {
        given().contentType(JSON).body("""
                {"jogador": "%s", "pontos": %d}
                """.formatted(jogador, pontos)).when().post("/api/ranking/pontuacoes").then().statusCode(200);
    }
}

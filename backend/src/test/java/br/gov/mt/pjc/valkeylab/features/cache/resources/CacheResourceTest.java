package br.gov.mt.pjc.valkeylab.features.cache.resources;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.hamcrest.Matchers.startsWith;

@QuarkusTest
class CacheResourceTest {

    @BeforeEach
    void limpar() {
        given().when().delete("/api/sistema/dados").then().statusCode(200);
    }

    @Test
    void deveAplicarCacheAsideComTtl() {
        given().when().get("/api/cache/cidades").then().statusCode(200).body("id", hasItem("cuiaba"));

        // 1ª leitura: cache miss → busca na fonte lenta e grava com SET ... EX
        given().when().get("/api/cache/clima/cuiaba?ttl=30").then()
                .statusCode(200)
                .body("dados.origem", equalTo("FONTE"))
                .body("dados.chave", equalTo("lab:cache:clima:cuiaba"))
                .body("comandos", contains(equalTo("GET lab:cache:clima:cuiaba"), startsWith("SET lab:cache:clima:cuiaba")))
                .body("duracaoMs", greaterThan(250f));

        // 2ª leitura: cache hit
        given().when().get("/api/cache/clima/cuiaba?ttl=30").then()
                .statusCode(200)
                .body("dados.origem", equalTo("CACHE"))
                .body("dados.ttlRestante", lessThanOrEqualTo(30))
                .body("comandos", contains("GET lab:cache:clima:cuiaba", "TTL lab:cache:clima:cuiaba"));

        given().when().get("/api/cache/clima").then().statusCode(200).body("dados", hasSize(1));

        given().when().delete("/api/cache/clima/cuiaba").then()
                .statusCode(200)
                .body("dados.removida", equalTo(true));

        given().when().get("/api/cache/clima/xyz").then().statusCode(404).body("mensagem", startsWith("Cidade não encontrada"));
        given().when().get("/api/cache/clima/cuiaba?ttl=1").then().statusCode(400);
    }
}

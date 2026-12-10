package br.gov.mt.pjc.valkeylab.features.pubsub.resources;

import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Flow;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@QuarkusTest
class PubSubResourceTest {

    private static final String MENSAGEM = """
            {"canal": "testes", "autor": "Ana", "texto": "Olá!"}
            """;

    @TestHTTPResource("/api/pubsub/canais/testes/mensagens")
    URI urlAssinatura;

    @Test
    void deveEntregarMensagemSomenteParaQuemEstaInscrito() throws InterruptedException {
        // ninguém inscrito: a mensagem se perde (Pub/Sub não armazena)
        given().contentType(JSON).body(MENSAGEM).when().post("/api/pubsub/mensagens").then()
                .statusCode(200)
                .body("dados.receptores", equalTo(0));

        List<String> eventos = new CopyOnWriteArrayList<>();
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpRequest assinatura = HttpRequest.newBuilder(urlAssinatura).header("Accept", "text/event-stream").build();
            CompletableFuture<HttpResponse<Void>> conexao = http.sendAsync(assinatura,
                    HttpResponse.BodyHandlers.fromLineSubscriber(new ColetorDeLinhas(eventos)));

            int receptores = 0;
            for (int tentativa = 0; tentativa < 50 && receptores == 0; tentativa++) {
                Thread.sleep(100);
                receptores = given().contentType(JSON).body(MENSAGEM).when().post("/api/pubsub/mensagens")
                        .then().statusCode(200).extract().path("dados.receptores");
            }
            assertEquals(1, receptores);

            for (int tentativa = 0; tentativa < 50 && eventos.isEmpty(); tentativa++) {
                Thread.sleep(100);
            }
            assertTrue(eventos.getFirst().contains("\"texto\":\"Olá!\""));
            conexao.cancel(true);
        }
    }

    /** Guarda as linhas "data:" do fluxo Server-Sent Events. */
    private static final class ColetorDeLinhas implements Flow.Subscriber<String> {
        private final List<String> eventos;

        ColetorDeLinhas(List<String> eventos) {
            this.eventos = eventos;
        }

        @Override
        public void onSubscribe(Flow.Subscription assinatura) {
            assinatura.request(Long.MAX_VALUE);
        }

        @Override
        public void onNext(String linha) {
            if (linha.startsWith("data:")) {
                eventos.add(linha.substring("data:".length()));
            }
        }

        @Override
        public void onError(Throwable erro) {
            // conexão encerrada pelo próprio teste
        }

        @Override
        public void onComplete() {
            // fim do fluxo
        }
    }
}

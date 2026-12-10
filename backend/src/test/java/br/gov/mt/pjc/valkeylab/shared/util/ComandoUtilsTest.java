package br.gov.mt.pjc.valkeylab.shared.util;

import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComandoUtilsTest {

    @Test
    void deveTokenizarRespeitandoAspas() {
        List<String> partes = ComandoUtils.tokenizar("SET \"minha chave\" 'valor com espaço' EX 60");
        assertEquals(List.of("SET", "minha chave", "valor com espaço", "EX", "60"), partes);
        assertEquals(List.of("SET", "k", ""), ComandoUtils.tokenizar("SET k \"\""));
        assertEquals(List.of("ECHO", "a\"b"), ComandoUtils.tokenizar("ECHO \"a\\\"b\""));
        assertThrows(BadRequestException.class, () -> ComandoUtils.tokenizar("GET \"aberto"));
    }

    @Test
    void deveFormatarComoValkeyCli() {
        assertEquals("GET lab:x", ComandoUtils.formatar("GET", "lab:x"));
        assertEquals("SET 'a b' '{\"n\":1}'", ComandoUtils.formatar("SET", "a b", "{\"n\":1}"));
        assertEquals("SET k \"it's\"", ComandoUtils.formatar("SET", "k", "it's"));
        assertEquals("SET k ''", ComandoUtils.formatar("SET", "k", ""));
        assertTrue(ComandoUtils.formatar("SET", "k", "x".repeat(200)).endsWith("…"));
    }
}

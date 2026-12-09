package com.kata.plataforma;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class GestionTest {
    @Test void borradorSinIntentos() {
        assertDoesNotThrow(() -> Api.validarEdicion("BORRADOR", false));
    }
    @Test void borradorConIntentos() {
        var error = assertThrows(ResponseStatusException.class,
                () -> Api.validarEdicion("BORRADOR", true));
        assertEquals(409, error.getStatusCode().value());
    }
    @Test void publicadaNoEditable() {
        assertThrows(ResponseStatusException.class, () -> Api.validarEdicion("PUBLICADA", false));
    }
    @Test void archivadaNoEditable() {
        assertThrows(ResponseStatusException.class, () -> Api.validarEdicion("ARCHIVADA", true));
    }
    @Test void conexionBaseDeDatos() {
        assertEquals(503, new ManejoExcepciones().baseNoDisponible(new RuntimeException()).getStatusCode().value());
    }
    @Test void metodoIncorrecto() {
        assertEquals(405, new ManejoExcepciones().metodoIncorrecto(new RuntimeException()).getStatusCode().value());
    }
}

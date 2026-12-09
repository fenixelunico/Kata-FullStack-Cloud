package com.kata.plataforma;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class ManejoExcepcionesTest {
    @Test void conservaEstadoYMensaje(){
        var manejador = new ManejoExcepciones();
        var respuesta = manejador.errorApi(new ResponseStatusException(HttpStatus.NOT_FOUND,"Pregunta no encontrada"));
        assertEquals(404,respuesta.getStatusCode().value());
        assertEquals("Pregunta no encontrada",respuesta.getBody().get("message"));
    }
    @Test void motorDeshabilitado(){
        var ejecutor = new Ejecutor();
        ejecutor.habilitado = false;
        var error = assertThrows(ResponseStatusException.class, () -> ejecutor.ejecutar("cobol","codigo",""));
        assertEquals(503,error.getStatusCode().value());
    }
    @Test void lenguajeInvalido(){
        var ejecutor = new Ejecutor();
        ejecutor.habilitado = true;
        assertFalse(ejecutor.ejecutar("otro","codigo","").exitoso());
    }
}

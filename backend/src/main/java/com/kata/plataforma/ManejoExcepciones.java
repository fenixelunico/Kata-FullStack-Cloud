package com.kata.plataforma;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
class ManejoExcepciones {
    private final Logger log = LoggerFactory.getLogger(ManejoExcepciones.class);

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String,String>> errorApi(ResponseStatusException ex){
        String mensaje = ex.getReason();
        if(mensaje == null) mensaje = "Operación no permitida";
        return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", mensaje));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<Map<String,String>> datosInvalidos(Exception ex){
        return ResponseEntity.badRequest().body(Map.of("message", "Revisa los datos ingresados"));
    }

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<Map<String,String>> metodoIncorrecto(Exception ex){return ResponseEntity.status(405).body(Map.of("message","Método HTTP no permitido"));}
    @ExceptionHandler(org.springframework.dao.DataAccessResourceFailureException.class)
    ResponseEntity<Map<String,String>> baseNoDisponible(Exception ex){return ResponseEntity.status(503).body(Map.of("message","Base de datos no disponible"));}
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    ResponseEntity<Map<String,String>> conflicto(Exception ex){return ResponseEntity.status(409).body(Map.of("message","La operación entra en conflicto con datos existentes"));}
    @ExceptionHandler(Exception.class)
    ResponseEntity<Map<String,String>> errorInterno(Exception ex){
        log.error("Error interno de la aplicación", ex);
        return ResponseEntity.internalServerError().body(Map.of("message", "No fue posible completar la operación"));
    }
}

package com.kata.plataforma;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalificacionTest {
    @Test void todosCorrectos(){ assertEquals(100, Api.calcularPuntaje(5,5,100)); }
    @Test void puntajeParcial(){ assertEquals(80, Api.calcularPuntaje(4,5,100)); }
    @Test void ningunoCorrecto(){ assertEquals(0, Api.calcularPuntaje(0,5,100)); }
    @Test void sinCasos(){ assertEquals(0, Api.calcularPuntaje(0,0,100)); }
    @Test void puntajeDePregunta(){ assertEquals(25, Api.calcularPuntaje(1,2,50)); }
}

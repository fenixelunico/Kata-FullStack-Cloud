package com.kata.plataforma;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class NormalizacionTest {
 @Test void ignoraSaltosDeLineaFinales(){assertEquals("8",Api.normalizar("8\r\n"));}
 @Test void conservaDiferenciasReales(){assertNotEquals(Api.normalizar("8"),Api.normalizar("9"));}
}

package app.genealogia.web;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LimitadorPeticionesTest {

    @Test
    void permiteHastaElMaximoYRechazaElResto() {
        LimitadorPeticiones limitador = new LimitadorPeticiones();
        for (int i = 0; i < 3; i++) {
            assertTrue(limitador.permitir("a", 3));
        }
        assertFalse(limitador.permitir("a", 3));
        assertTrue(limitador.permitir("b", 3), "otra clave tiene su propio limite");
    }
}

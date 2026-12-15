package ru.ithb.linux;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {

    @Test
    void greetingUsesProvidedName() {
        assertEquals("Hello, DevOps!", App.greeting(" DevOps "));
    }

    @Test
    void greetingRejectsBlankName() {
        assertThrows(IllegalArgumentException.class, () -> App.greeting("   "));
        assertThrows(IllegalArgumentException.class, () -> App.greeting(null));
    }

    @Test
    void sumAddsNumbers() {
        assertEquals(5, App.sum(2, 3));
        assertEquals(-1, App.sum(2, -3));
    }
}

package com.skillforge.competitions.services;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClassementServiceTest {
    private final LocalDateTime limite = LocalDateTime.of(2026, 12, 1, 12, 0);
    private final BigDecimal tarif = new BigDecimal("5.00");

    @Test
    void soumissionPonctuelleSansPenalite() {
        assertEquals(new BigDecimal("0.00"),
                ClassementService.calculerPenalite(limite, limite, tarif));
    }

    @Test
    void chaqueHeureCommenceeEstPenalisee() {
        assertEquals(new BigDecimal("10.00"),
                ClassementService.calculerPenalite(limite, limite.plusHours(1).plusMinutes(1), tarif));
    }

    @Test
    void uneHeureExacteNEstCompteeQuUneFois() {
        assertEquals(new BigDecimal("5.00"),
                ClassementService.calculerPenalite(limite, limite.plusHours(1), tarif));
    }
}

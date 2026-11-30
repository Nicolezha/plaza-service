package com.pragma.powerup.infrastructure.out.pin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomPinGeneratorAdapterTest {

    private final RandomPinGeneratorAdapter pinGenerator = new RandomPinGeneratorAdapter();

    @Test
    void generatePinShouldReturnSixNumericDigits() {
        for (int i = 0; i < 50; i++) {
            String pin = pinGenerator.generatePin();
            assertTrue(pin.matches("^\\d{6}$"), "Expected 6 numeric digits, got: " + pin);
        }
    }
}

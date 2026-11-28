package com.pragma.powerup.infrastructure.out.pin;

import com.pragma.powerup.domain.spi.IPinGeneratorPort;

import java.security.SecureRandom;

public class RandomPinGeneratorAdapter  implements IPinGeneratorPort {
    private final SecureRandom random = new SecureRandom();

    @Override
    public String generatePin() {
        return String.format("%06d", random.nextInt(1_000_000));
    }
}

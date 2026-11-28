package com.pragma.powerup.infrastructure.out.feign;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class SmsRequestDto {

    private String phone;
    private String message;
}

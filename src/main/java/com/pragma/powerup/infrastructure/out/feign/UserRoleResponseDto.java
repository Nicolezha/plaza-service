package com.pragma.powerup.infrastructure.out.feign;

import com.pragma.powerup.domain.model.Role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserRoleResponseDto {

    private Long id;
    private Role role;
}

package com.pragma.powerup.infrastructure.out.feign;

import com.pragma.powerup.infrastructure.out.feign.dto.response.UserPhoneResponseDto;
import com.pragma.powerup.infrastructure.out.feign.dto.response.UserRoleResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", url = "${user-service.url}")
public interface IUserFeignClient {

    @GetMapping("/api/v1/user/{id}")
    UserRoleResponseDto getUserRole(@PathVariable("id") Long id);

    @GetMapping("/api/v1/user/{id}/phone")
    UserPhoneResponseDto getUserPhone(@PathVariable("id") Long id);

}

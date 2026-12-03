package com.pragma.powerup.infrastructure.out.feign;

import com.pragma.powerup.infrastructure.out.feign.dto.request.TraceabilityRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "traceability-service", url = "${traceability-service.url}")
public interface ITraceabilityFeignClient {

    @PostMapping("/api/v1/traceability")
    void saveTraceability(@RequestBody TraceabilityRequestDto request);
}

package com.trustchain.common;

import com.trustchain.chain.ChainClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class HealthController {

    private final ChainClient chainClient;

    public HealthController(ChainClient chainClient) {
        this.chainClient = chainClient;
    }

    @GetMapping("/api/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("chainAvailable", chainClient.available());
        return ApiResponse.ok(data);
    }
}

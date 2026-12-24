package com.trustchain.verify;

import com.trustchain.common.ApiResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/verify")
public class VerifyController {

    private final VerifyService verifyService;

    public VerifyController(VerifyService verifyService) {
        this.verifyService = verifyService;
    }

    @PostMapping("/file")
    public ApiResponse<Map<String, Object>> verifyFile(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(verifyService.verifyByFile(file));
    }

    @PostMapping("/evidence")
    public ApiResponse<Map<String, Object>> verifyEvidence(
            @RequestParam("evidenceNo") String evidenceNo,
            @RequestParam(value = "file", required = false) MultipartFile file
    ) {
        return ApiResponse.ok(verifyService.verifyByNo(evidenceNo, file));
    }
}

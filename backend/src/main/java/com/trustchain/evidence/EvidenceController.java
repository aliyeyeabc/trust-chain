package com.trustchain.evidence;

import com.trustchain.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/evidences")
public class EvidenceController {

    private final EvidenceService evidenceService;

    public EvidenceController(EvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> issue(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "remark", required = false) String remark
    ) {
        return ApiResponse.ok(evidenceService.issue(file, remark));
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.ok(evidenceService.list(limit));
    }

    @GetMapping("/{evidenceNo}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable String evidenceNo) {
        return ApiResponse.ok(evidenceService.detail(evidenceNo));
    }

    @PostMapping("/{evidenceNo}/revoke")
    public ApiResponse<Map<String, Object>> revoke(
            @PathVariable String evidenceNo,
            @Valid @RequestBody RevokeRequest request
    ) {
        return ApiResponse.ok(evidenceService.revoke(evidenceNo, request.reason()));
    }

    @PostMapping("/{evidenceNo}/retry")
    public ApiResponse<Map<String, Object>> retry(@PathVariable String evidenceNo) {
        return ApiResponse.ok(evidenceService.retry(evidenceNo));
    }

    public record RevokeRequest(@NotBlank(message = "作废原因不能为空") String reason) {
    }
}

package com.trustchain.audit;

import com.trustchain.auth.AuthUser;
import com.trustchain.auth.SecurityUtils;
import com.trustchain.common.ApiResponse;
import com.trustchain.common.BusinessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list(@RequestParam(defaultValue = "100") int limit) {
        AuthUser user = SecurityUtils.currentUser();
        if (!user.isAdmin()) {
            throw new BusinessException(403, "只有管理员可以查看审计日志");
        }
        int size = Math.min(Math.max(limit, 1), 500);
        return ApiResponse.ok(auditService.latest(size));
    }
}

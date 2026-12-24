package com.trustchain.org;

import com.trustchain.audit.AuditService;
import com.trustchain.auth.AuthUser;
import com.trustchain.auth.SecurityUtils;
import com.trustchain.common.ApiResponse;
import com.trustchain.common.BusinessException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Set<String> ROLES = Set.of("ADMIN", "ISSUER", "VERIFIER");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> list() {
        requireAdmin();
        List<Map<String, Object>> users = userRepository.findAll().stream().map(this::toView).toList();
        return ApiResponse.ok(users);
    }

    @PostMapping
    public ApiResponse<Map<String, Object>> create(@Valid @RequestBody CreateUserRequest request) {
        AuthUser admin = requireAdmin();
        if (!ROLES.contains(request.role())) {
            throw new BusinessException("角色只能是 ADMIN、ISSUER 或 VERIFIER");
        }
        if (userRepository.findByUsername(request.username()) != null) {
            throw new BusinessException("用户名已存在");
        }
        UserAccount user = new UserAccount();
        user.setOrgId(admin.getOrgId());
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName() == null || request.displayName().isBlank()
                ? request.username()
                : request.displayName());
        user.setRole(request.role());
        user.setEnabled(true);
        Long id = userRepository.insert(user);
        auditService.record(admin, "CREATE_USER", "USER", String.valueOf(id), "创建用户 " + request.username());
        return ApiResponse.ok(toView(userRepository.findById(id)));
    }

    @PostMapping("/{id}/enabled")
    public ApiResponse<Void> setEnabled(@PathVariable Long id, @RequestBody EnableRequest request) {
        AuthUser admin = requireAdmin();
        UserAccount target = userRepository.findById(id);
        if (target == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (admin.getId().equals(id) && !request.enabled()) {
            throw new BusinessException("不能停用当前登录的管理员");
        }
        userRepository.updateEnabled(id, request.enabled());
        if (!request.enabled()) {
            userRepository.revokeAllRefreshTokens(id);
        }
        auditService.record(admin, request.enabled() ? "ENABLE_USER" : "DISABLE_USER", "USER", String.valueOf(id), target.getUsername());
        return ApiResponse.ok(null);
    }

    private AuthUser requireAdmin() {
        AuthUser user = SecurityUtils.currentUser();
        if (!user.isAdmin()) {
            throw new BusinessException(403, "只有管理员可以管理用户");
        }
        return user;
    }

    private Map<String, Object> toView(UserAccount user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("displayName", user.getDisplayName());
        data.put("role", user.getRole());
        data.put("enabled", user.isEnabled());
        data.put("createdAt", user.getCreatedAt());
        return data;
    }

    public record CreateUserRequest(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password,
            String displayName,
            @NotBlank(message = "角色不能为空") String role
    ) {
    }

    public record EnableRequest(boolean enabled) {
    }
}

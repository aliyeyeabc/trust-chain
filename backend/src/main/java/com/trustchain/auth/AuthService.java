package com.trustchain.auth;

import com.trustchain.audit.AuditService;
import com.trustchain.common.BusinessException;
import com.trustchain.common.HashUtils;
import com.trustchain.config.TrustChainProperties;
import com.trustchain.org.UserAccount;
import com.trustchain.org.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Order(2)
public class AuthService implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TrustChainProperties properties;
    private final AuditService auditService;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TrustChainProperties properties,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
        this.auditService = auditService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (properties.getJwt().getSecret() == null || properties.getJwt().getSecret().length() < 32) {
            throw new IllegalStateException("请在本地配置中设置至少 32 字节的 trustchain.jwt.secret");
        }
        Long orgId = userRepository.ensureDefaultOrg();
        if (userRepository.countUsers() == 0) {
            String username = properties.getAdmin().getUsername();
            String password = properties.getAdmin().getPassword();
            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                throw new IllegalStateException("首次启动需要在本地配置中设置 trustchain.admin.username 和 trustchain.admin.password");
            }
            UserAccount admin = new UserAccount();
            admin.setOrgId(orgId);
            admin.setUsername(username);
            admin.setPasswordHash(passwordEncoder.encode(password));
            admin.setDisplayName("管理员");
            admin.setRole("ADMIN");
            admin.setEnabled(true);
            userRepository.insert(admin);
        }
    }

    @Transactional
    public Map<String, Object> login(String username, String password) {
        UserAccount account = userRepository.findByUsername(username);
        if (account == null || !account.isEnabled() || !passwordEncoder.matches(password, account.getPasswordHash())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        auditService.record(account.toAuthUser(), "LOGIN", "USER", String.valueOf(account.getId()), "登录成功");
        return issueTokens(account);
    }

    @Transactional
    public Map<String, Object> refresh(String refreshToken) {
        String tokenHash = HashUtils.sha256Hex(refreshToken.getBytes());
        Long userId = userRepository.findValidRefreshUserId(tokenHash);
        if (userId == null) {
            throw new BusinessException(401, "刷新令牌无效或已过期");
        }
        UserAccount account = userRepository.findById(userId);
        if (account == null || !account.isEnabled()) {
            throw new BusinessException(401, "账号不可用");
        }
        userRepository.revokeRefreshToken(tokenHash);
        return issueTokens(account);
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            userRepository.revokeRefreshToken(HashUtils.sha256Hex(refreshToken.getBytes()));
        }
        AuthUser user = null;
        try {
            user = SecurityUtils.currentUser();
        } catch (BusinessException ignored) {
            // logout can happen with only a refresh token
        }
        if (user != null) {
            auditService.record(user, "LOGOUT", "USER", String.valueOf(user.getId()), "退出登录");
        }
    }

    public Map<String, Object> profile() {
        AuthUser user = SecurityUtils.currentUser();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("displayName", user.getDisplayName());
        data.put("role", user.getRole());
        data.put("orgId", user.getOrgId());
        return data;
    }

    private Map<String, Object> issueTokens(UserAccount account) {
        AuthUser user = account.toAuthUser();
        String accessToken = jwtService.createAccessToken(user);
        String refreshToken = randomToken();
        OffsetDateTime expiresAt = OffsetDateTime.now().plusDays(properties.getJwt().getRefreshTokenDays());
        userRepository.saveRefreshToken(account.getId(), HashUtils.sha256Hex(refreshToken.getBytes()), expiresAt);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);
        data.put("tokenType", "Bearer");
        data.put("expiresIn", properties.getJwt().getAccessTokenMinutes() * 60);
        data.put("user", profileOf(user));
        return data;
    }

    private Map<String, Object> profileOf(AuthUser user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("username", user.getUsername());
        data.put("displayName", user.getDisplayName());
        data.put("role", user.getRole());
        return data;
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}

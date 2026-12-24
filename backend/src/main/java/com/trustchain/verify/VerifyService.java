package com.trustchain.verify;

import com.trustchain.audit.AuditService;
import com.trustchain.auth.AuthUser;
import com.trustchain.auth.SecurityUtils;
import com.trustchain.chain.ChainClient;
import com.trustchain.chain.ChainEvidence;
import com.trustchain.chain.EvidenceSigner;
import com.trustchain.common.BusinessException;
import com.trustchain.common.HashUtils;
import com.trustchain.evidence.EvidenceRecord;
import com.trustchain.evidence.EvidenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class VerifyService {

    private final ChainClient chainClient;
    private final EvidenceSigner evidenceSigner;
    private final EvidenceRepository evidenceRepository;
    private final AuditService auditService;

    public VerifyService(
            ChainClient chainClient,
            EvidenceSigner evidenceSigner,
            EvidenceRepository evidenceRepository,
            AuditService auditService
    ) {
        this.chainClient = chainClient;
        this.evidenceSigner = evidenceSigner;
        this.evidenceRepository = evidenceRepository;
        this.auditService = auditService;
    }

    public Map<String, Object> verifyByFile(MultipartFile file) {
        AuthUser user = requireVerifier();
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请上传待核验文件");
        }
        String sha256;
        try (InputStream in = file.getInputStream()) {
            sha256 = HashUtils.sha256Hex(in);
        } catch (Exception ex) {
            throw new BusinessException("读取待核验文件失败");
        }
        List<String> evidenceNos = chainClient.getNosByHash(sha256);
        if (evidenceNos.isEmpty()) {
            Map<String, Object> result = result("NOT_FOUND", "未登记", sha256, null, null);
            auditService.record(user, "VERIFY", "FILE", sha256, "NOT_FOUND");
            return result;
        }
        ChainEvidence chosen = null;
        for (String evidenceNo : evidenceNos) {
            ChainEvidence current = chainClient.getByNo(evidenceNo);
            if (!current.isExists()) {
                continue;
            }
            if (chosen == null || current.getStatus() == 1) {
                chosen = current;
            }
            if (current.getStatus() == 1) {
                break;
            }
        }
        Map<String, Object> result = judge(sha256, chosen, true);
        auditService.record(user, "VERIFY", "FILE", sha256, String.valueOf(result.get("code")));
        return result;
    }

    public Map<String, Object> verifyByNo(String evidenceNo, MultipartFile file) {
        AuthUser user = requireVerifier();
        ChainEvidence chainEvidence = chainClient.getByNo(evidenceNo);
        if (!chainEvidence.isExists()) {
            Map<String, Object> result = result("NOT_FOUND", "未登记", null, evidenceNo, null);
            auditService.record(user, "VERIFY", "EVIDENCE", evidenceNo, "NOT_FOUND");
            return result;
        }
        String sha256 = chainEvidence.getFileHash();
        boolean hashMatched = true;
        if (file != null && !file.isEmpty()) {
            try (InputStream in = file.getInputStream()) {
                sha256 = HashUtils.sha256Hex(in);
            } catch (Exception ex) {
                throw new BusinessException("读取待核验文件失败");
            }
            hashMatched = sha256.equalsIgnoreCase(chainEvidence.getFileHash());
        }
        Map<String, Object> result = judge(sha256, chainEvidence, hashMatched);
        auditService.record(user, "VERIFY", "EVIDENCE", evidenceNo, String.valueOf(result.get("code")));
        return result;
    }

    private Map<String, Object> judge(String uploadedHash, ChainEvidence chainEvidence, boolean hashMatched) {
        if (chainEvidence == null || !chainEvidence.isExists()) {
            return result("NOT_FOUND", "未登记", uploadedHash, null, null);
        }
        if (!hashMatched || !uploadedHash.equalsIgnoreCase(chainEvidence.getFileHash())) {
            return result("TAMPERED", "内容被篡改", uploadedHash, chainEvidence.getEvidenceNo(), chainEvidence);
        }
        String payload = EvidenceSigner.payload(
                chainEvidence.getEvidenceNo(),
                chainEvidence.getFileHash(),
                (int) chainEvidence.getVersion(),
                chainEvidence.getIssuerId(),
                chainEvidence.getIssuedAt()
        );
        if (!evidenceSigner.verify(payload, chainEvidence.getSignature())) {
            return result("BAD_SIGNATURE", "签名校验失败", uploadedHash, chainEvidence.getEvidenceNo(), chainEvidence);
        }
        if (chainEvidence.getStatus() == 2) {
            return result("REVOKED", "已作废", uploadedHash, chainEvidence.getEvidenceNo(), chainEvidence);
        }
        if (chainEvidence.getStatus() == 3) {
            return result("SUPERSEDED", "已被新版本替代", uploadedHash, chainEvidence.getEvidenceNo(), chainEvidence);
        }
        if (chainEvidence.getStatus() != 1) {
            return result("INVALID", "存证状态无效", uploadedHash, chainEvidence.getEvidenceNo(), chainEvidence);
        }
        return result("PASSED", "通过", uploadedHash, chainEvidence.getEvidenceNo(), chainEvidence);
    }

    private Map<String, Object> result(String code, String message, String sha256, String evidenceNo, ChainEvidence chainEvidence) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("code", code);
        data.put("message", message);
        data.put("passed", "PASSED".equals(code));
        data.put("sha256", sha256);
        data.put("evidenceNo", evidenceNo);
        if (chainEvidence != null) {
            data.put("chainStatus", chainEvidence.statusName());
            data.put("issuerId", chainEvidence.getIssuerId());
            data.put("version", chainEvidence.getVersion());
            data.put("issuedAt", chainEvidence.getIssuedAt());
            data.put("supersededBy", chainEvidence.getSupersededBy());
            data.put("revokeReason", chainEvidence.getRevokeReason());
        }
        EvidenceRecord local = evidenceNo == null ? null : evidenceRepository.findByNo(evidenceNo);
        if (local != null) {
            data.put("fileName", local.getOriginalName());
            data.put("bizStatus", local.getBizStatus());
        }
        return data;
    }

    private AuthUser requireVerifier() {
        AuthUser user = SecurityUtils.currentUser();
        if (!user.canVerify()) {
            throw new BusinessException(403, "当前角色不能核验");
        }
        if (!chainClient.available()) {
            throw new BusinessException(503, "链节点尚未就绪，暂时不能核验");
        }
        return user;
    }
}

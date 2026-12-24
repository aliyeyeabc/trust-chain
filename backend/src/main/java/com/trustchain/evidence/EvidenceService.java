package com.trustchain.evidence;

import com.trustchain.audit.AuditService;
import com.trustchain.auth.AuthUser;
import com.trustchain.auth.SecurityUtils;
import com.trustchain.chain.ChainClient;
import com.trustchain.chain.ChainTxResult;
import com.trustchain.chain.EvidenceSigner;
import com.trustchain.common.BusinessException;
import com.trustchain.file.FileStorage;
import com.trustchain.file.StoredFile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EvidenceService {

    private final EvidenceRepository evidenceRepository;
    private final FileStorage fileStorage;
    private final EvidenceSigner evidenceSigner;
    private final ChainClient chainClient;
    private final AuditService auditService;

    public EvidenceService(
            EvidenceRepository evidenceRepository,
            FileStorage fileStorage,
            EvidenceSigner evidenceSigner,
            ChainClient chainClient,
            AuditService auditService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.fileStorage = fileStorage;
        this.evidenceSigner = evidenceSigner;
        this.chainClient = chainClient;
        this.auditService = auditService;
    }

    @Transactional
    public Map<String, Object> issue(MultipartFile file, String remark) {
        AuthUser user = SecurityUtils.currentUser();
        if (!user.canIssue()) {
            throw new BusinessException(403, "当前角色不能签发");
        }
        if (!chainClient.available()) {
            throw new BusinessException(503, "链节点尚未就绪，暂时不能签发");
        }

        StoredFile storedFile = fileStorage.save(file);
        Long fileId = evidenceRepository.insertFile(
                file.getOriginalFilename() == null ? "unnamed" : file.getOriginalFilename(),
                storedFile.getStoredPath(),
                file.getContentType(),
                storedFile.getSizeBytes(),
                storedFile.getSha256(),
                user.getId()
        );

        String evidenceNo = nextEvidenceNo();
        OffsetDateTime issuedAt = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
        String issuerId = evidenceSigner.issuerId();
        String payload = EvidenceSigner.payload(evidenceNo, storedFile.getSha256(), 1, issuerId, issuedAt.toEpochSecond());
        String signature = evidenceSigner.sign(payload);

        EvidenceRecord record = new EvidenceRecord();
        record.setEvidenceNo(evidenceNo);
        record.setFileId(fileId);
        record.setVersion(1);
        record.setIssuerId(issuerId);
        record.setIssuedAt(issuedAt);
        record.setSignature(signature);
        record.setBizStatus("CONFIRMING");
        record.setRemark(remark);
        record.setCreatedBy(user.getId());
        Long evidenceId = evidenceRepository.insertEvidence(record);

        ChainTxResult txResult = chainClient.issue(
                evidenceNo,
                storedFile.getSha256(),
                issuerId,
                issuedAt.toEpochSecond(),
                1,
                signature,
                ""
        );
        evidenceRepository.insertTx(
                evidenceId,
                "ISSUE",
                txResult.getTxHash(),
                txResult.getBlockNumber(),
                txResult.getContractAddress(),
                txResult.isSuccess(),
                txResult.isSuccess() ? null : txResult.getMessage()
        );

        if (!txResult.isSuccess()) {
            evidenceRepository.updateChainResult(evidenceId, "FAILED", null);
            auditService.record(user, "ISSUE_FAILED", "EVIDENCE", evidenceNo, txResult.getMessage());
            throw new BusinessException("上链失败: " + txResult.getMessage());
        }

        evidenceRepository.updateChainResult(evidenceId, "ACTIVE", "ACTIVE");
        auditService.record(user, "ISSUE", "EVIDENCE", evidenceNo, storedFile.getSha256());
        return toView(evidenceRepository.findByNo(evidenceNo));
    }

    @Transactional
    public Map<String, Object> retry(String evidenceNo) {
        AuthUser user = SecurityUtils.currentUser();
        if (!user.canIssue()) {
            throw new BusinessException(403, "当前角色不能重试上链");
        }
        EvidenceRecord record = requireRecord(evidenceNo);
        if (!"FAILED".equals(record.getBizStatus()) && !"CONFIRMING".equals(record.getBizStatus())) {
            throw new BusinessException("只有失败或待确认的存证可以重试");
        }
        ChainTxResult txResult = chainClient.issue(
                record.getEvidenceNo(),
                record.getSha256(),
                record.getIssuerId(),
                record.getIssuedAt().toEpochSecond(),
                record.getVersion(),
                record.getSignature(),
                record.getPreviousEvidenceNo() == null ? "" : record.getPreviousEvidenceNo()
        );
        evidenceRepository.insertTx(
                record.getId(),
                "ISSUE_RETRY",
                txResult.getTxHash(),
                txResult.getBlockNumber(),
                txResult.getContractAddress(),
                txResult.isSuccess(),
                txResult.isSuccess() ? null : txResult.getMessage()
        );
        if (!txResult.isSuccess()) {
            evidenceRepository.updateChainResult(record.getId(), "FAILED", null);
            throw new BusinessException("重试上链失败: " + txResult.getMessage());
        }
        evidenceRepository.updateChainResult(record.getId(), "ACTIVE", "ACTIVE");
        auditService.record(user, "ISSUE_RETRY", "EVIDENCE", evidenceNo, "重试成功");
        return toView(evidenceRepository.findByNo(evidenceNo));
    }

    @Transactional
    public Map<String, Object> revoke(String evidenceNo, String reason) {
        AuthUser user = SecurityUtils.currentUser();
        if (!user.canRevoke()) {
            throw new BusinessException(403, "当前角色不能作废存证");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("请填写作废原因");
        }
        EvidenceRecord record = requireRecord(evidenceNo);
        if (!"ACTIVE".equals(record.getBizStatus()) || !"ACTIVE".equals(record.getChainStatus())) {
            throw new BusinessException("只有已生效且有效的存证可以作废");
        }
        ChainTxResult txResult = chainClient.revoke(evidenceNo, reason);
        evidenceRepository.insertTx(
                record.getId(),
                "REVOKE",
                txResult.getTxHash(),
                txResult.getBlockNumber(),
                txResult.getContractAddress(),
                txResult.isSuccess(),
                txResult.isSuccess() ? null : txResult.getMessage()
        );
        if (!txResult.isSuccess()) {
            auditService.record(user, "REVOKE_FAILED", "EVIDENCE", evidenceNo, txResult.getMessage());
            throw new BusinessException("作废上链失败: " + txResult.getMessage());
        }
        evidenceRepository.markRevoked(record.getId(), reason);
        auditService.record(user, "REVOKE", "EVIDENCE", evidenceNo, reason);
        return toView(evidenceRepository.findByNo(evidenceNo));
    }

    public List<Map<String, Object>> list(int limit) {
        SecurityUtils.currentUser();
        return evidenceRepository.list(Math.min(Math.max(limit, 1), 200)).stream().map(this::toView).toList();
    }

    public Map<String, Object> detail(String evidenceNo) {
        SecurityUtils.currentUser();
        return toView(requireRecord(evidenceNo));
    }

    private EvidenceRecord requireRecord(String evidenceNo) {
        EvidenceRecord record = evidenceRepository.findByNo(evidenceNo);
        if (record == null) {
            throw new BusinessException(404, "存证不存在");
        }
        return record;
    }

    private String nextEvidenceNo() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        int seq = evidenceRepository.nextSequence(date);
        if (seq > 9999) {
            throw new BusinessException("当日存证编号已用尽");
        }
        return "EV" + date + String.format("%04d", seq);
    }

    public Map<String, Object> toView(EvidenceRecord record) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", record.getId());
        data.put("evidenceNo", record.getEvidenceNo());
        data.put("fileName", record.getOriginalName());
        data.put("sha256", record.getSha256());
        data.put("sizeBytes", record.getSizeBytes());
        data.put("version", record.getVersion());
        data.put("issuerId", record.getIssuerId());
        data.put("issuedAt", record.getIssuedAt());
        data.put("bizStatus", record.getBizStatus());
        data.put("chainStatus", record.getChainStatus());
        data.put("previousEvidenceNo", record.getPreviousEvidenceNo());
        data.put("supersededBy", record.getSupersededBy());
        data.put("revokeReason", record.getRevokeReason());
        data.put("remark", record.getRemark());
        data.put("createdAt", record.getCreatedAt());
        return data;
    }
}

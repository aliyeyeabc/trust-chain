package com.trustchain.evidence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class EvidenceRepository {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<EvidenceRecord> mapper = (rs, rowNum) -> {
        EvidenceRecord record = new EvidenceRecord();
        record.setId(rs.getLong("id"));
        record.setEvidenceNo(rs.getString("evidence_no"));
        record.setFileId(rs.getLong("file_id"));
        record.setOriginalName(rs.getString("original_name"));
        record.setSha256(rs.getString("sha256"));
        record.setSizeBytes(rs.getLong("size_bytes"));
        record.setVersion(rs.getInt("version"));
        record.setIssuerId(rs.getString("issuer_id"));
        record.setIssuedAt(toOffset(rs.getTimestamp("issued_at")));
        record.setSignature(rs.getString("signature"));
        record.setBizStatus(rs.getString("biz_status"));
        record.setChainStatus(rs.getString("chain_status"));
        record.setPreviousEvidenceNo(rs.getString("previous_evidence_no"));
        record.setSupersededBy(rs.getString("superseded_by"));
        record.setRevokeReason(rs.getString("revoke_reason"));
        record.setRemark(rs.getString("remark"));
        record.setCreatedBy(rs.getLong("created_by"));
        record.setCreatedAt(toOffset(rs.getTimestamp("created_at")));
        return record;
    };

    public EvidenceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int nextSequence(String date) {
        Integer current = jdbcTemplate.query(
                "SELECT next_val FROM tc_evidence_seq WHERE seq_date = ? FOR UPDATE",
                rs -> rs.next() ? rs.getInt("next_val") : null,
                date
        );
        if (current == null) {
            jdbcTemplate.update("INSERT INTO tc_evidence_seq (seq_date, next_val) VALUES (?, ?)", date, 2);
            return 1;
        }
        jdbcTemplate.update("UPDATE tc_evidence_seq SET next_val = ? WHERE seq_date = ?", current + 1, date);
        return current;
    }

    public Long insertFile(String originalName, String storedPath, String contentType, long sizeBytes, String sha256, Long uploadedBy) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO tc_file (original_name, stored_path, content_type, size_bytes, sha256, uploaded_by) VALUES (?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, originalName);
            ps.setString(2, storedPath);
            ps.setString(3, contentType);
            ps.setLong(4, sizeBytes);
            ps.setString(5, sha256);
            ps.setLong(6, uploadedBy);
            return ps;
        }, keyHolder);
        return generatedId(keyHolder);
    }

    public Long insertEvidence(EvidenceRecord record) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    """
                    INSERT INTO tc_evidence (
                        evidence_no, file_id, version, issuer_id, issued_at, signature, biz_status, chain_status,
                        previous_evidence_no, remark, created_by
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, record.getEvidenceNo());
            ps.setLong(2, record.getFileId());
            ps.setInt(3, record.getVersion());
            ps.setString(4, record.getIssuerId());
            ps.setTimestamp(5, Timestamp.from(record.getIssuedAt().toInstant()));
            ps.setString(6, record.getSignature());
            ps.setString(7, record.getBizStatus());
            ps.setString(8, record.getChainStatus());
            ps.setString(9, record.getPreviousEvidenceNo());
            ps.setString(10, record.getRemark());
            ps.setLong(11, record.getCreatedBy());
            return ps;
        }, keyHolder);
        return generatedId(keyHolder);
    }

    public void updateChainResult(Long id, String bizStatus, String chainStatus) {
        jdbcTemplate.update(
                "UPDATE tc_evidence SET biz_status = ?, chain_status = ?, updated_at = NOW() WHERE id = ?",
                bizStatus,
                chainStatus,
                id
        );
    }

    public void markRevoked(Long id, String reason) {
        jdbcTemplate.update(
                "UPDATE tc_evidence SET biz_status = 'ACTIVE', chain_status = 'REVOKED', revoke_reason = ?, updated_at = NOW() WHERE id = ?",
                reason,
                id
        );
    }

    public void insertTx(Long evidenceId, String action, String txHash, Long blockNumber, String contractAddress, boolean success, String errorMessage) {
        jdbcTemplate.update(
                "INSERT INTO tc_chain_tx (evidence_id, action, tx_hash, block_number, contract_address, success, error_message) VALUES (?, ?, ?, ?, ?, ?, ?)",
                evidenceId,
                action,
                txHash,
                blockNumber,
                contractAddress,
                success,
                errorMessage
        );
    }

    public EvidenceRecord findByNo(String evidenceNo) {
        List<EvidenceRecord> records = jdbcTemplate.query(baseSelect() + " WHERE e.evidence_no = ?", mapper, evidenceNo);
        return records.isEmpty() ? null : records.get(0);
    }

    public List<EvidenceRecord> findByHash(String sha256) {
        return jdbcTemplate.query(baseSelect() + " WHERE f.sha256 = ? ORDER BY e.id DESC", mapper, sha256);
    }

    public List<EvidenceRecord> list(int limit) {
        return jdbcTemplate.query(baseSelect() + " ORDER BY e.id DESC LIMIT ?", mapper, limit);
    }

    public String findStoredPath(Long fileId) {
        List<String> paths = jdbcTemplate.query(
                "SELECT stored_path FROM tc_file WHERE id = ?",
                (rs, rowNum) -> rs.getString("stored_path"),
                fileId
        );
        return paths.isEmpty() ? null : paths.get(0);
    }

    private String baseSelect() {
        return """
                SELECT e.*, f.original_name, f.sha256, f.size_bytes
                FROM tc_evidence e
                JOIN tc_file f ON f.id = e.file_id
                """;
    }

    private OffsetDateTime toOffset(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }

    private Long generatedId(KeyHolder keyHolder) {
        if (keyHolder.getKeys() != null && keyHolder.getKeys().get("id") instanceof Number number) {
            return number.longValue();
        }
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("未获取到生成的主键");
        }
        return key.longValue();
    }
}

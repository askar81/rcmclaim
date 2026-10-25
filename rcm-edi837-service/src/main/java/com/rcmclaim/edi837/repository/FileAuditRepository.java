package com.rcmclaim.edi837.repository;

import com.rcmclaim.edi837.domain.FileAuditEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileAuditRepository extends JpaRepository<FileAuditEntity, Long> {
}

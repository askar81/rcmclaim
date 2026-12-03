package com.rcmclaim.edi837.response.repository;

import com.rcmclaim.edi837.response.domain.ResponseFileEntity;
import com.rcmclaim.edi837.response.domain.ResponseFileStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResponseFileRepository extends JpaRepository<ResponseFileEntity, Long> {

    Optional<ResponseFileEntity> findByClearinghouseAndFileName(String clearinghouse, String fileName);

    List<ResponseFileEntity> findByStatus(ResponseFileStatus status);
}

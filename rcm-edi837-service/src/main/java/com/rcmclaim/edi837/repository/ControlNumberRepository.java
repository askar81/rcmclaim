package com.rcmclaim.edi837.repository;

import com.rcmclaim.edi837.domain.ControlNumberEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ControlNumberRepository extends JpaRepository<ControlNumberEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ControlNumberEntity c where c.id = :id")
    Optional<ControlNumberEntity> findByIdForUpdate(@Param("id") String id);
}

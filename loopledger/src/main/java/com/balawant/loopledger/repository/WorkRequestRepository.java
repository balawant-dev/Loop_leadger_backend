package com.balawant.loopledger.repository;

import com.balawant.loopledger.entity.WorkRequest;
import com.balawant.loopledger.entity.WorkRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkRequestRepository extends JpaRepository<WorkRequest, Long> {
    List<WorkRequest> findByStatusOrderByCreatedAtDesc(WorkRequestStatus status);
    List<WorkRequest> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from WorkRequest request where request.id = :id")
    Optional<WorkRequest> findByIdForUpdate(@Param("id") Long id);
}

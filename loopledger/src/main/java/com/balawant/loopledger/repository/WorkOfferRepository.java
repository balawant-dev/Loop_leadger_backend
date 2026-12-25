package com.balawant.loopledger.repository;

import com.balawant.loopledger.entity.WorkOffer;
import com.balawant.loopledger.entity.WorkOfferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WorkOfferRepository extends JpaRepository<WorkOffer, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select offer from WorkOffer offer where offer.id = :id")
    Optional<WorkOffer> findByIdForUpdate(@Param("id") Long id);

    boolean existsByWorkRequestIdAndWorkerId(Long workRequestId, Long workerId);
    List<WorkOffer> findByWorkRequestIdOrderByCreatedAtAsc(Long workRequestId);
    List<WorkOffer> findByWorkerIdOrderByCreatedAtDesc(Long workerId);
    long countByWorkRequestIdAndStatusIn(Long workRequestId, Collection<WorkOfferStatus> statuses);
}

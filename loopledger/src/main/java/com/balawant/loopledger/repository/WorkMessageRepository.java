package com.balawant.loopledger.repository;

import com.balawant.loopledger.entity.WorkMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkMessageRepository extends JpaRepository<WorkMessage, Long> {
    List<WorkMessage> findByOfferIdOrderByCreatedAtAsc(Long offerId);
}

package com.balawant.loopledger.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "work_offers", uniqueConstraints = {
        @UniqueConstraint(name = "uk_work_offer_request_worker", columnNames = {"work_request_id", "worker_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOffer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_request_id", nullable = false)
    private WorkRequest workRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id", nullable = false)
    private User worker;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_proposed_by_id", nullable = false)
    private User lastProposedBy;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal proposedAmount;

    @Column(precision = 12, scale = 2)
    private BigDecimal agreedAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkOfferStatus status;

    @Column(nullable = false)
    private Boolean workerMarkedComplete;

    @Column(nullable = false)
    private Boolean ownerConfirmedCash;

    @Column(nullable = false)
    private Boolean workerConfirmedCashReceived;

    private LocalDateTime completedAt;
    private LocalDateTime cashConfirmedAt;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}

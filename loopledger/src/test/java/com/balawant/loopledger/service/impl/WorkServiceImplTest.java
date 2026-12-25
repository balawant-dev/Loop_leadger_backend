package com.balawant.loopledger.service.impl;

import com.balawant.loopledger.entity.*;
import com.balawant.loopledger.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkServiceImplTest {
    private WorkRequestRepository requestRepository;
    private WorkOfferRepository offerRepository;
    private WorkServiceImpl workService;

    @BeforeEach
    void setUp() {
        requestRepository = mock(WorkRequestRepository.class);
        offerRepository = mock(WorkOfferRepository.class);
        workService = new WorkServiceImpl(
                requestRepository,
                offerRepository,
                mock(WorkMessageRepository.class),
                mock(UserRepository.class));
    }

    @Test
    void acceptingLatestProposalLocksAmountAndFillsRequestedPosition() {
        User owner = user(1L, "owner@example.com");
        User worker = user(2L, "worker@example.com");
        WorkRequest request = workRequest(owner, 1);
        WorkOffer offer = workOffer(request, worker, WorkOfferStatus.NEGOTIATING);
        offer.setLastProposedBy(worker);
        offer.setProposedAmount(new BigDecimal("750.00"));

        when(requestRepository.findByIdForUpdate(request.getId())).thenReturn(Optional.of(request));
        when(offerRepository.findById(offer.getId())).thenReturn(Optional.of(offer));
        when(offerRepository.findByIdForUpdate(offer.getId())).thenReturn(Optional.of(offer));
        when(offerRepository.countByWorkRequestIdAndStatusIn(any(), any())).thenReturn(0L);
        when(offerRepository.save(any(WorkOffer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = workService.acceptOffer(offer.getId(), owner.getEmail());

        assertEquals(new BigDecimal("750.00"), response.getAgreedAmount());
        assertEquals(WorkOfferStatus.ACCEPTED, offer.getStatus());
        assertEquals(WorkRequestStatus.IN_PROGRESS, request.getStatus());
    }

    @Test
    void offerBecomesPaidOnlyAfterOwnerAndWorkerConfirmCash() {
        User owner = user(1L, "owner@example.com");
        User worker = user(2L, "worker@example.com");
        WorkRequest request = workRequest(owner, 1);
        request.setStatus(WorkRequestStatus.IN_PROGRESS);
        WorkOffer offer = workOffer(request, worker, WorkOfferStatus.COMPLETED);

        when(offerRepository.findByIdForUpdate(offer.getId())).thenReturn(Optional.of(offer));
        when(offerRepository.save(any(WorkOffer.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(offerRepository.countByWorkRequestIdAndStatusIn(request.getId(), List.of(WorkOfferStatus.PAID)))
                .thenReturn(1L);

        var ownerResponse = workService.confirmCashPayment(offer.getId(), owner.getEmail());
        assertEquals(WorkOfferStatus.COMPLETED, ownerResponse.getStatus());
        assertTrue(ownerResponse.getOwnerConfirmedCash());
        assertEquals(WorkRequestStatus.IN_PROGRESS, request.getStatus());

        var workerResponse = workService.confirmCashReceived(offer.getId(), worker.getEmail());
        assertEquals(WorkOfferStatus.PAID, workerResponse.getStatus());
        assertTrue(workerResponse.getWorkerConfirmedCashReceived());
        assertEquals(WorkRequestStatus.COMPLETED, request.getStatus());
    }

    private User user(Long id, String email) {
        return User.builder().id(id).email(email).fullName(email).phoneNumber("9876543210").build();
    }

    private WorkRequest workRequest(User owner, int workersNeeded) {
        return WorkRequest.builder()
                .id(10L)
                .owner(owner)
                .title("Harvest work")
                .workersNeeded(workersNeeded)
                .status(WorkRequestStatus.OPEN)
                .build();
    }

    private WorkOffer workOffer(WorkRequest request, User worker, WorkOfferStatus status) {
        return WorkOffer.builder()
                .id(20L)
                .workRequest(request)
                .worker(worker)
                .lastProposedBy(worker)
                .proposedAmount(new BigDecimal("750.00"))
                .status(status)
                .workerMarkedComplete(status == WorkOfferStatus.COMPLETED)
                .ownerConfirmedCash(false)
                .workerConfirmedCashReceived(false)
                .build();
    }
}

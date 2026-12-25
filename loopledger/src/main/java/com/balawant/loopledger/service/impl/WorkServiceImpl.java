package com.balawant.loopledger.service.impl;

import com.balawant.loopledger.dto.request.WorkMessageRequest;
import com.balawant.loopledger.dto.request.WorkOfferCounterRequest;
import com.balawant.loopledger.dto.request.WorkOfferCreateRequest;
import com.balawant.loopledger.dto.request.WorkRequestCreateRequest;
import com.balawant.loopledger.dto.response.WorkMessageResponse;
import com.balawant.loopledger.dto.response.WorkOfferResponse;
import com.balawant.loopledger.dto.response.WorkRequestResponse;
import com.balawant.loopledger.entity.*;
import com.balawant.loopledger.exception.ApiException;
import com.balawant.loopledger.exception.ResourceNotFoundException;
import com.balawant.loopledger.repository.*;
import com.balawant.loopledger.service.WorkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkServiceImpl implements WorkService {
    private static final List<WorkOfferStatus> ACTIVE_CONTRACT_STATUSES = List.of(
            WorkOfferStatus.ACCEPTED, WorkOfferStatus.COMPLETED, WorkOfferStatus.PAID);

    private final WorkRequestRepository requestRepository;
    private final WorkOfferRepository offerRepository;
    private final WorkMessageRepository messageRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public WorkRequestResponse createRequest(WorkRequestCreateRequest request, String ownerEmail) {
        if (request.getWorkDate() != null && request.getWorkDate().isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Work date cannot be in the past.");
        }
        User owner = getUser(ownerEmail);
        WorkRequest workRequest = WorkRequest.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .category(request.getCategory())
                .location(request.getLocation().trim())
                .workDate(request.getWorkDate())
                .workersNeeded(request.getWorkersNeeded() == null ? 1 : request.getWorkersNeeded())
                .expectedPayPerWorker(request.getExpectedPayPerWorker())
                .status(WorkRequestStatus.OPEN)
                .owner(owner)
                .build();
        return mapRequest(requestRepository.save(workRequest));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkRequestResponse> getOpenRequests() {
        return requestRepository.findByStatusOrderByCreatedAtDesc(WorkRequestStatus.OPEN)
                .stream().map(this::mapRequest).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkRequestResponse getRequest(Long id) {
        WorkRequest request = getWorkRequest(id);
        if (request.getStatus() != WorkRequestStatus.OPEN) {
            throw new ResourceNotFoundException("Open work request not found");
        }
        return mapRequest(request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkRequestResponse> getMyRequests(String ownerEmail) {
        User owner = getUser(ownerEmail);
        return requestRepository.findByOwnerIdOrderByCreatedAtDesc(owner.getId())
                .stream().map(this::mapRequest).toList();
    }

    @Override
    @Transactional
    public void cancelRequest(Long id, String ownerEmail) {
        WorkRequest request = requestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work request not found"));
        requireOwner(request, ownerEmail);
        if (request.getStatus() != WorkRequestStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Only an open work request can be cancelled.");
        }
        if (offerRepository.countByWorkRequestIdAndStatusIn(id, ACTIVE_CONTRACT_STATUSES) > 0) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This request has an agreed worker contract and cannot be cancelled.");
        }
        request.setStatus(WorkRequestStatus.CANCELLED);
        offerRepository.findByWorkRequestIdOrderByCreatedAtAsc(id).stream()
                .filter(offer -> offer.getStatus() == WorkOfferStatus.NEGOTIATING)
                .forEach(offer -> offer.setStatus(WorkOfferStatus.REJECTED));
    }

    @Override
    @Transactional
    public WorkOfferResponse createOffer(Long requestId, WorkOfferCreateRequest request, String workerEmail) {
        WorkRequest workRequest = requestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Work request not found"));
        User worker = getUser(workerEmail);
        if (workRequest.getOwner().getId().equals(worker.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot apply to your own work request.");
        }
        if (workRequest.getStatus() != WorkRequestStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "This work request is no longer accepting offers.");
        }
        long acceptedCount = offerRepository.countByWorkRequestIdAndStatusIn(requestId, ACTIVE_CONTRACT_STATUSES);
        if (acceptedCount >= workRequest.getWorkersNeeded()) {
            throw new ApiException(HttpStatus.CONFLICT, "All worker positions for this request are filled.");
        }
        if (offerRepository.existsByWorkRequestIdAndWorkerId(requestId, worker.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already submitted an offer for this request.");
        }
        WorkOffer offer = WorkOffer.builder()
                .workRequest(workRequest)
                .worker(worker)
                .lastProposedBy(worker)
                .proposedAmount(request.getProposedAmount())
                .status(WorkOfferStatus.NEGOTIATING)
                .workerMarkedComplete(false)
                .ownerConfirmedCash(false)
                .workerConfirmedCashReceived(false)
                .build();
        return mapOffer(offerRepository.save(offer));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOfferResponse> getRequestOffers(Long requestId, String ownerEmail) {
        WorkRequest request = getWorkRequest(requestId);
        requireOwner(request, ownerEmail);
        return offerRepository.findByWorkRequestIdOrderByCreatedAtAsc(requestId)
                .stream().map(this::mapOffer).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOfferResponse> getMyOffers(String workerEmail) {
        User worker = getUser(workerEmail);
        return offerRepository.findByWorkerIdOrderByCreatedAtDesc(worker.getId())
                .stream().map(this::mapOffer).toList();
    }

    @Override
    @Transactional
    public WorkOfferResponse counterOffer(Long offerId, WorkOfferCounterRequest request, String participantEmail) {
        WorkOffer offer = getOfferForUpdate(offerId);
        requireParticipant(offer, participantEmail);
        if (offer.getStatus() != WorkOfferStatus.NEGOTIATING) {
            throw new ApiException(HttpStatus.CONFLICT, "Price can only be negotiated before an offer is accepted.");
        }
        if (offer.getLastProposedBy().getEmail().equalsIgnoreCase(participantEmail)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "The other participant must respond before you can make another counter-offer.");
        }
        offer.setProposedAmount(request.getAmount());
        offer.setLastProposedBy(getUser(participantEmail));
        return mapOffer(offerRepository.save(offer));
    }

    @Override
    @Transactional
    public WorkOfferResponse acceptOffer(Long offerId, String participantEmail) {
        WorkOffer offer = getOffer(offerId);
        WorkRequest request = requestRepository.findByIdForUpdate(offer.getWorkRequest().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Work request not found"));
        offer = getOfferForUpdate(offerId);
        requireParticipant(offer, participantEmail);
        if (offer.getStatus() != WorkOfferStatus.NEGOTIATING) {
            throw new ApiException(HttpStatus.CONFLICT, "This offer is no longer awaiting acceptance.");
        }
        if (offer.getLastProposedBy().getEmail().equalsIgnoreCase(participantEmail)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The other participant must accept the latest price.");
        }
        if (request.getStatus() != WorkRequestStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "This work request is no longer accepting workers.");
        }
        long acceptedCount = offerRepository.countByWorkRequestIdAndStatusIn(
                request.getId(), ACTIVE_CONTRACT_STATUSES);
        if (acceptedCount >= request.getWorkersNeeded()) {
            throw new ApiException(HttpStatus.CONFLICT, "All worker positions for this request are filled.");
        }

        offer.setAgreedAmount(offer.getProposedAmount());
        offer.setStatus(WorkOfferStatus.ACCEPTED);
        if (acceptedCount + 1 >= request.getWorkersNeeded()) {
            request.setStatus(WorkRequestStatus.IN_PROGRESS);
        }
        return mapOffer(offerRepository.save(offer));
    }

    @Override
    @Transactional
    public WorkOfferResponse rejectOffer(Long offerId, String ownerEmail) {
        WorkOffer offer = getOfferForUpdate(offerId);
        requireOwner(offer.getWorkRequest(), ownerEmail);
        if (offer.getStatus() != WorkOfferStatus.NEGOTIATING) {
            throw new ApiException(HttpStatus.CONFLICT, "Only a pending offer can be rejected.");
        }
        offer.setStatus(WorkOfferStatus.REJECTED);
        return mapOffer(offerRepository.save(offer));
    }

    @Override
    @Transactional
    public WorkMessageResponse sendMessage(Long offerId, WorkMessageRequest request, String senderEmail) {
        WorkOffer offer = getOffer(offerId);
        requireParticipant(offer, senderEmail);
        if (offer.getStatus() == WorkOfferStatus.REJECTED || offer.getStatus() == WorkOfferStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "Chat is closed for this offer.");
        }
        WorkMessage message = WorkMessage.builder()
                .offer(offer)
                .sender(getUser(senderEmail))
                .message(request.getMessage().trim())
                .build();
        return mapMessage(messageRepository.save(message));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkMessageResponse> getMessages(Long offerId, String participantEmail) {
        WorkOffer offer = getOffer(offerId);
        requireParticipant(offer, participantEmail);
        return messageRepository.findByOfferIdOrderByCreatedAtAsc(offerId)
                .stream().map(this::mapMessage).toList();
    }

    @Override
    @Transactional
    public WorkOfferResponse markWorkComplete(Long offerId, String workerEmail) {
        WorkOffer offer = getOfferForUpdate(offerId);
        if (!offer.getWorker().getEmail().equalsIgnoreCase(workerEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the hired worker can mark this work complete.");
        }
        if (offer.getStatus() != WorkOfferStatus.ACCEPTED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only an accepted, unpaid job can be marked complete.");
        }
        offer.setWorkerMarkedComplete(true);
        offer.setCompletedAt(LocalDateTime.now());
        offer.setStatus(WorkOfferStatus.COMPLETED);
        return mapOffer(offerRepository.save(offer));
    }

    @Override
    @Transactional
    public WorkOfferResponse confirmCashPayment(Long offerId, String ownerEmail) {
        WorkOffer offer = getOfferForUpdate(offerId);
        requireOwner(offer.getWorkRequest(), ownerEmail);
        if (offer.getStatus() != WorkOfferStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "The worker must mark the agreed work complete before cash payment can be confirmed.");
        }
        offer.setOwnerConfirmedCash(true);
        offer.setCashConfirmedAt(LocalDateTime.now());
        offer = offerRepository.save(offer);

        if (Boolean.TRUE.equals(offer.getWorkerConfirmedCashReceived())) {
            markPaid(offer);
        }
        return mapOffer(offer);
    }

    @Override
    @Transactional
    public WorkOfferResponse confirmCashReceived(Long offerId, String workerEmail) {
        WorkOffer offer = getOfferForUpdate(offerId);
        if (!offer.getWorker().getEmail().equalsIgnoreCase(workerEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the hired worker can confirm cash was received.");
        }
        if (offer.getStatus() != WorkOfferStatus.COMPLETED
                || !Boolean.TRUE.equals(offer.getOwnerConfirmedCash())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "The work requester must confirm cash payment before you confirm receipt.");
        }
        offer.setWorkerConfirmedCashReceived(true);
        offer = offerRepository.save(offer);
        markPaid(offer);
        return mapOffer(offer);
    }

    private void markPaid(WorkOffer offer) {
        offer.setStatus(WorkOfferStatus.PAID);
        offerRepository.save(offer);
        WorkRequest request = offer.getWorkRequest();
        long paidCount = offerRepository.countByWorkRequestIdAndStatusIn(
                request.getId(), List.of(WorkOfferStatus.PAID));
        if (paidCount >= request.getWorkersNeeded()) {
            request.setStatus(WorkRequestStatus.COMPLETED);
        }
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found"));
    }

    private WorkRequest getWorkRequest(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work request not found"));
    }

    private WorkOffer getOffer(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work offer not found"));
    }

    private WorkOffer getOfferForUpdate(Long id) {
        return offerRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work offer not found"));
    }

    private void requireOwner(WorkRequest request, String email) {
        if (!request.getOwner().getEmail().equalsIgnoreCase(email)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the person who posted this work can perform this action.");
        }
    }

    private void requireParticipant(WorkOffer offer, String email) {
        if (!offer.getWorker().getEmail().equalsIgnoreCase(email)
                && !offer.getWorkRequest().getOwner().getEmail().equalsIgnoreCase(email)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the worker and work requester can access this offer.");
        }
    }

    private WorkRequestResponse mapRequest(WorkRequest request) {
        return WorkRequestResponse.builder()
                .id(request.getId())
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .location(request.getLocation())
                .workDate(request.getWorkDate())
                .workersNeeded(request.getWorkersNeeded())
                .expectedPayPerWorker(request.getExpectedPayPerWorker())
                .status(request.getStatus())
                .ownerId(request.getOwner().getId())
                .ownerName(request.getOwner().getFullName())
                .createdAt(request.getCreatedAt())
                .build();
    }

    private WorkOfferResponse mapOffer(WorkOffer offer) {
        User owner = offer.getWorkRequest().getOwner();
        return WorkOfferResponse.builder()
                .id(offer.getId())
                .workRequestId(offer.getWorkRequest().getId())
                .workTitle(offer.getWorkRequest().getTitle())
                .ownerId(owner.getId())
                .ownerName(owner.getFullName())
                .ownerPhone(owner.getPhoneNumber())
                .workerId(offer.getWorker().getId())
                .workerName(offer.getWorker().getFullName())
                .workerPhone(offer.getWorker().getPhoneNumber())
                .proposedAmount(offer.getProposedAmount())
                .lastProposedById(offer.getLastProposedBy().getId())
                .agreedAmount(offer.getAgreedAmount())
                .status(offer.getStatus())
                .workerMarkedComplete(offer.getWorkerMarkedComplete())
                .ownerConfirmedCash(offer.getOwnerConfirmedCash())
                .workerConfirmedCashReceived(offer.getWorkerConfirmedCashReceived())
                .createdAt(offer.getCreatedAt())
                .completedAt(offer.getCompletedAt())
                .cashConfirmedAt(offer.getCashConfirmedAt())
                .build();
    }

    private WorkMessageResponse mapMessage(WorkMessage message) {
        return WorkMessageResponse.builder()
                .id(message.getId())
                .offerId(message.getOffer().getId())
                .senderId(message.getSender().getId())
                .senderName(message.getSender().getFullName())
                .message(message.getMessage())
                .createdAt(message.getCreatedAt())
                .build();
    }
}

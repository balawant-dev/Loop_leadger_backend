package com.balawant.loopledger.service;

import com.balawant.loopledger.dto.request.WorkMessageRequest;
import com.balawant.loopledger.dto.request.WorkOfferCounterRequest;
import com.balawant.loopledger.dto.request.WorkOfferCreateRequest;
import com.balawant.loopledger.dto.request.WorkRequestCreateRequest;
import com.balawant.loopledger.dto.response.WorkMessageResponse;
import com.balawant.loopledger.dto.response.WorkOfferResponse;
import com.balawant.loopledger.dto.response.WorkRequestResponse;

import java.util.List;

public interface WorkService {
    WorkRequestResponse createRequest(WorkRequestCreateRequest request, String ownerEmail);
    List<WorkRequestResponse> getOpenRequests();
    WorkRequestResponse getRequest(Long id);
    List<WorkRequestResponse> getMyRequests(String ownerEmail);
    void cancelRequest(Long id, String ownerEmail);
    WorkOfferResponse createOffer(Long requestId, WorkOfferCreateRequest request, String workerEmail);
    List<WorkOfferResponse> getRequestOffers(Long requestId, String ownerEmail);
    List<WorkOfferResponse> getMyOffers(String workerEmail);
    WorkOfferResponse counterOffer(Long offerId, WorkOfferCounterRequest request, String participantEmail);
    WorkOfferResponse acceptOffer(Long offerId, String participantEmail);
    WorkOfferResponse rejectOffer(Long offerId, String ownerEmail);
    WorkMessageResponse sendMessage(Long offerId, WorkMessageRequest request, String senderEmail);
    List<WorkMessageResponse> getMessages(Long offerId, String participantEmail);
    WorkOfferResponse markWorkComplete(Long offerId, String workerEmail);
    WorkOfferResponse confirmCashPayment(Long offerId, String ownerEmail);
    WorkOfferResponse confirmCashReceived(Long offerId, String workerEmail);
}

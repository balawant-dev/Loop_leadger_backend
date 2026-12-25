package com.balawant.loopledger.controller;

import com.balawant.loopledger.dto.request.WorkMessageRequest;
import com.balawant.loopledger.dto.request.WorkOfferCounterRequest;
import com.balawant.loopledger.dto.response.WorkMessageResponse;
import com.balawant.loopledger.dto.response.WorkOfferResponse;
import com.balawant.loopledger.service.WorkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/work-offers")
@RequiredArgsConstructor
public class WorkOfferController {
    private final WorkService workService;

    @GetMapping("/my")
    public ResponseEntity<List<WorkOfferResponse>> getMyOffers(Authentication authentication) {
        return ResponseEntity.ok(workService.getMyOffers(authentication.getName()));
    }

    @PutMapping("/{id}/counter")
    public ResponseEntity<WorkOfferResponse> counterOffer(
            @PathVariable Long id, @Valid @RequestBody WorkOfferCounterRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(workService.counterOffer(id, request, authentication.getName()));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<WorkOfferResponse> acceptOffer(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.acceptOffer(id, authentication.getName()));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<WorkOfferResponse> rejectOffer(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.rejectOffer(id, authentication.getName()));
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<List<WorkMessageResponse>> getMessages(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.getMessages(id, authentication.getName()));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<WorkMessageResponse> sendMessage(
            @PathVariable Long id, @Valid @RequestBody WorkMessageRequest request, Authentication authentication) {
        return ResponseEntity.ok(workService.sendMessage(id, request, authentication.getName()));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<WorkOfferResponse> markComplete(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.markWorkComplete(id, authentication.getName()));
    }

    @PostMapping("/{id}/cash-payment")
    public ResponseEntity<WorkOfferResponse> confirmCashPayment(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.confirmCashPayment(id, authentication.getName()));
    }

    @PostMapping("/{id}/cash-received")
    public ResponseEntity<WorkOfferResponse> confirmCashReceived(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.confirmCashReceived(id, authentication.getName()));
    }
}

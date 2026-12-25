package com.balawant.loopledger.controller;

import com.balawant.loopledger.dto.request.*;
import com.balawant.loopledger.dto.response.WorkMessageResponse;
import com.balawant.loopledger.dto.response.WorkOfferResponse;
import com.balawant.loopledger.dto.response.WorkRequestResponse;
import com.balawant.loopledger.service.WorkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/work-requests")
@RequiredArgsConstructor
public class WorkController {
    private final WorkService workService;

    @PostMapping
    public ResponseEntity<WorkRequestResponse> createRequest(
            @Valid @RequestBody WorkRequestCreateRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workService.createRequest(request, authentication.getName()));
    }

    @GetMapping
    public ResponseEntity<List<WorkRequestResponse>> getOpenRequests() {
        return ResponseEntity.ok(workService.getOpenRequests());
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkRequestResponse> getRequest(@PathVariable Long id) {
        return ResponseEntity.ok(workService.getRequest(id));
    }

    @GetMapping("/my")
    public ResponseEntity<List<WorkRequestResponse>> getMyRequests(Authentication authentication) {
        return ResponseEntity.ok(workService.getMyRequests(authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelRequest(@PathVariable Long id, Authentication authentication) {
        workService.cancelRequest(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/offers")
    public ResponseEntity<WorkOfferResponse> createOffer(
            @PathVariable Long id, @Valid @RequestBody WorkOfferCreateRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workService.createOffer(id, request, authentication.getName()));
    }

    @GetMapping("/{id}/offers")
    public ResponseEntity<List<WorkOfferResponse>> getRequestOffers(
            @PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(workService.getRequestOffers(id, authentication.getName()));
    }
}

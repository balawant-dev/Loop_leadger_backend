package com.balawant.loopledger.controller;

import com.balawant.loopledger.dto.request.ListingRequest;
import com.balawant.loopledger.dto.response.ListingResponse;
import com.balawant.loopledger.entity.ListingType;
import com.balawant.loopledger.service.ListingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/listings")
@RequiredArgsConstructor
public class ListingController {

    private final ListingService listingService;

    @PostMapping
    public ResponseEntity<ListingResponse> createListing(
            @Valid @RequestBody ListingRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(listingService.createListing(request, authentication.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ListingResponse> updateListing(
            @PathVariable Long id,
            @Valid @RequestBody ListingRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(listingService.updateListing(id, request, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteListing(
            @PathVariable Long id,
            Authentication authentication) {
        listingService.deleteListing(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ListingResponse> getListing(@PathVariable Long id) {
        return ResponseEntity.ok(listingService.getListingById(id));
    }

    @GetMapping
    public ResponseEntity<List<ListingResponse>> getAllListings() {
        return ResponseEntity.ok(listingService.getAllListings());
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<List<ListingResponse>> getByType(@PathVariable ListingType type) {
        return ResponseEntity.ok(listingService.getListingsByType(type));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ListingResponse>> getMyListings(Authentication authentication) {
        return ResponseEntity.ok(listingService.getMyListings(authentication.getName()));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ListingResponse>> searchByLocation(@RequestParam String location) {
        return ResponseEntity.ok(listingService.searchByLocation(location));
    }
}

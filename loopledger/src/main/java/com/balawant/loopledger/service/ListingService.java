package com.balawant.loopledger.service;

import com.balawant.loopledger.dto.request.ListingRequest;
import com.balawant.loopledger.dto.response.ListingResponse;
import com.balawant.loopledger.entity.ListingType;

import java.util.List;

public interface ListingService {
    ListingResponse createListing(ListingRequest request, String userEmail);
    ListingResponse updateListing(Long id, ListingRequest request, String userEmail);
    void deleteListing(Long id, String userEmail);
    ListingResponse getListingById(Long id);
    List<ListingResponse> getAllListings();
    List<ListingResponse> getListingsByType(ListingType type);
    List<ListingResponse> getMyListings(String userEmail);
    List<ListingResponse> searchByLocation(String location);
}

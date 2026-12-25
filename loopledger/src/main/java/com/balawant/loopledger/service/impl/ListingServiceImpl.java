package com.balawant.loopledger.service.impl;

import com.balawant.loopledger.dto.request.ListingRequest;
import com.balawant.loopledger.dto.response.ListingResponse;
import com.balawant.loopledger.entity.Listing;
import com.balawant.loopledger.entity.ListingType;
import com.balawant.loopledger.entity.User;
import com.balawant.loopledger.exception.ApiException;
import com.balawant.loopledger.exception.ResourceNotFoundException;
import com.balawant.loopledger.repository.ListingRepository;
import com.balawant.loopledger.repository.UserRepository;
import com.balawant.loopledger.service.ListingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ListingServiceImpl implements ListingService {

    private final ListingRepository listingRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public ListingResponse createListing(ListingRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Listing listing = Listing.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .price(request.getPrice())
                .imageUrl(request.getImageUrl())
                .listingType(request.getListingType())
                .category(request.getCategory())
                .location(request.getLocation() != null ? request.getLocation() : user.getLocation())
                .user(user)
                .isActive(true)
                .build();

        listing = listingRepository.save(listing);
        return mapToResponse(listing);
    }

    @Override
    @Transactional
    public ListingResponse updateListing(Long id, ListingRequest request, String userEmail) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));

        if (!listing.getUser().getEmail().equals(userEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only update your own listings.");
        }

        listing.setTitle(request.getTitle());
        listing.setDescription(request.getDescription());
        listing.setPrice(request.getPrice());
        listing.setImageUrl(request.getImageUrl());
        listing.setCategory(request.getCategory());
        listing.setLocation(request.getLocation());

        listing = listingRepository.save(listing);
        return mapToResponse(listing);
    }

    @Override
    @Transactional
    public void deleteListing(Long id, String userEmail) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));

        if (!listing.getUser().getEmail().equals(userEmail)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own listings.");
        }

        listing.setIsActive(false);
        listingRepository.save(listing);
    }

    @Override
    public ListingResponse getListingById(Long id) {
        Listing listing = listingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Listing not found"));
        return mapToResponse(listing);
    }

    @Override
    public List<ListingResponse> getAllListings() {
        return listingRepository.findAll().stream()
                .filter(Listing::getIsActive)
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<ListingResponse> getListingsByType(ListingType type) {
        return listingRepository.findByListingTypeAndIsActiveTrue(type).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<ListingResponse> getMyListings(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return listingRepository.findByUserIdAndIsActiveTrue(user.getId()).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<ListingResponse> searchByLocation(String location) {
        return listingRepository.findByLocationContainingIgnoreCaseAndIsActiveTrue(location).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private ListingResponse mapToResponse(Listing listing) {
        return ListingResponse.builder()
                .id(listing.getId())
                .title(listing.getTitle())
                .description(listing.getDescription())
                .price(listing.getPrice())
                .imageUrl(listing.getImageUrl())
                .listingType(listing.getListingType())
                .category(listing.getCategory())
                .location(listing.getLocation())
                .userId(listing.getUser().getId())
                .userName(listing.getUser().getFullName())
                .userPhone(listing.getUser().getPhoneNumber())
                .createdAt(listing.getCreatedAt())
                .build();
    }
}

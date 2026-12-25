package com.balawant.loopledger.repository;

import com.balawant.loopledger.entity.Listing;
import com.balawant.loopledger.entity.ListingType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ListingRepository extends JpaRepository<Listing, Long> {
    List<Listing> findByUserIdAndIsActiveTrue(Long userId);
    List<Listing> findByListingTypeAndIsActiveTrue(ListingType type);
    List<Listing> findByLocationContainingIgnoreCaseAndIsActiveTrue(String location);
    List<Listing> findByCategoryAndIsActiveTrue(String category);
}

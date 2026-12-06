package com.illauction.repository;

import com.illauction.entity.AuctionSetControl;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AuctionSetControlRepository
    extends JpaRepository<AuctionSetControl, Long> {

    List<AuctionSetControl> findByRoomIdOrderByIdAsc(Long roomId);

    List<AuctionSetControl> findByRoomIdAndStatusOrderByIdAsc(
        Long roomId, String status
    );

    Optional<AuctionSetControl>
        findByRoomIdAndAuctionRoundAndCategoryAndSetNumber(
            Long roomId, String auctionRound, String category, Integer setNumber
        );
}

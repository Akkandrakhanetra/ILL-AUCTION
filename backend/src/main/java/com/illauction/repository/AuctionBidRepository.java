package com.illauction.repository;

import com.illauction.entity.AuctionBid;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuctionBidRepository extends JpaRepository<AuctionBid, Long> {
    List<AuctionBid> findByLotIdOrderByCreatedAtAsc(Long lotId);
    List<AuctionBid> findByRoomIdOrderByCreatedAtAsc(Long roomId);
}

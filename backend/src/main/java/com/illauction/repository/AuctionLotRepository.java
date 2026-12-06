package com.illauction.repository;

import com.illauction.entity.AuctionLot;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface AuctionLotRepository extends JpaRepository<AuctionLot, Long> {
    List<AuctionLot> findByRoomIdOrderByLotNumberAsc(Long roomId);
    boolean existsByRoomId(Long roomId);
    long countByRoomId(Long roomId);
    List<AuctionLot> findByRoomIdAndLotStatusOrderByLotNumberAsc(Long roomId, String lotStatus);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from AuctionLot l where l.id = :lotId and l.roomId = :roomId")
    Optional<AuctionLot> findLockedLot(
        @Param("roomId") Long roomId,
        @Param("lotId") Long lotId
    );
}

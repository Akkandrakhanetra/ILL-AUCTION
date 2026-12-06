package com.illauction.repository;

import com.illauction.entity.RoomFranchise;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface RoomFranchiseRepository extends JpaRepository<RoomFranchise, Long> {
    List<RoomFranchise> findByRoomId(Long roomId);
    Optional<RoomFranchise> findByRoomIdAndFranchiseId(Long roomId, Long franchiseId);
    long countByRoomIdAndHumanControlledTrue(Long roomId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from RoomFranchise f where f.id = :id and f.roomId = :roomId")
    Optional<RoomFranchise> findLockedByRoomAndId(
        @Param("roomId") Long roomId,
        @Param("id") Long id
    );
}

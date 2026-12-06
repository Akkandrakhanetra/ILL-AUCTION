package com.illauction.repository;

import com.illauction.entity.RoomSquadPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RoomSquadPlayerRepository extends JpaRepository<RoomSquadPlayer, Long> {
    List<RoomSquadPlayer> findByRoomIdAndRoomFranchiseId(Long roomId, Long roomFranchiseId);
    boolean existsByRoomIdAndPlayerId(Long roomId, Long playerId);
}

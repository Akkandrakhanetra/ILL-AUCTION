package com.illauction.repository;

import com.illauction.entity.AiPriorityTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AiPriorityTargetRepository extends JpaRepository<AiPriorityTarget, Long> {
    List<AiPriorityTarget> findByRoomId(Long roomId);
    List<AiPriorityTarget> findByRoomIdAndRoomFranchiseIdAndActiveTrue(
        Long roomId, Long roomFranchiseId
    );

    Optional<AiPriorityTarget> findByRoomIdAndRoomFranchiseIdAndPlayerIdAndActiveTrue(
        Long roomId, Long roomFranchiseId, Long playerId
    );

    boolean existsByRoomIdAndRoomFranchiseIdAndPlayerId(
        Long roomId, Long roomFranchiseId, Long playerId
    );
}

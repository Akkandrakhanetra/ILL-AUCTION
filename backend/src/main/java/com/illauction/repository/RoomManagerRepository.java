package com.illauction.repository;

import com.illauction.entity.RoomManager;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RoomManagerRepository extends JpaRepository<RoomManager, Long> {
    List<RoomManager> findByRoomId(Long roomId);
    Optional<RoomManager> findByRoomIdAndManagerKey(Long roomId, String managerKey);
    boolean existsByRoomIdAndRoomFranchiseIdAndManagerRole(
        Long roomId, Long roomFranchiseId, String managerRole);
}

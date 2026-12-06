package com.illauction.repository;

import com.illauction.entity.AiFranchisePriorityTarget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AiFranchisePriorityTargetRepository
    extends JpaRepository<AiFranchisePriorityTarget, Long> {

    List<AiFranchisePriorityTarget> findByFranchiseIdAndActiveTrue(Long franchiseId);

    Optional<AiFranchisePriorityTarget> findByFranchiseIdAndPlayerIdAndActiveTrue(
        Long franchiseId, Long playerId
    );
}

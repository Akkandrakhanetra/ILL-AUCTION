package com.illauction.repository;

import com.illauction.entity.Franchise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FranchiseRepository extends JpaRepository<Franchise, Long> {

    Optional<Franchise> findByShortName(String shortName);

    boolean existsByShortName(String shortName);
}

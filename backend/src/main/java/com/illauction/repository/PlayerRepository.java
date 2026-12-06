
package com.illauction.repository;

import com.illauction.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {

    List<Player> findByFullNameContainingIgnoreCase(String fullName);

    List<Player> findByCountryIgnoreCase(String country);

    List<Player> findByPrimaryRoleIgnoreCase(String primaryRole);

    List<Player> findByPlayedInIpl2026True();

    List<Player> findByIsMarqueeTrue();

    boolean existsByFullNameIgnoreCaseAndCountryIgnoreCase(
        String fullName,
        String country
    );

    Optional<Player> findByFullNameIgnoreCase(String fullName);

    Optional<Player> findByFullNameIgnoreCaseAndCountryIgnoreCase(
        String fullName,
        String country
    );
}



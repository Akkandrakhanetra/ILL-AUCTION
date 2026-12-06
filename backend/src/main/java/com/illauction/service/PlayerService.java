
package com.illauction.service;

import com.illauction.entity.Player;
import com.illauction.repository.PlayerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;

    public PlayerService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    // Get all players
    public List<Player> getAllPlayers() {
        return playerRepository.findAll();
    }

    // Get one player by ID
    public Player getPlayerById(Long id) {
        return playerRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Player not found with ID: " + id));
    }

    // Search players by name
    public List<Player> searchPlayers(String name) {
        return playerRepository.findByFullNameContainingIgnoreCase(name);
    }

    // Get players who appeared in IPL 2026
    public List<Player> getIpl2026Players() {
        return playerRepository.findByPlayedInIpl2026True();
    }

    

    // Get marquee players
    public List<Player> getMarqueePlayers() {
        return playerRepository.findByIsMarqueeTrue();
    }

    // Add a new player
    @Transactional
    public Player createPlayer(Player player) {

        if (player.getFullName() == null ||
            player.getFullName().isBlank()) {
            throw new IllegalArgumentException("Player name is required");
        }

        if (player.getCountry() == null ||
            player.getCountry().isBlank()) {
            throw new IllegalArgumentException("Player country is required");
        }

        if (playerRepository.existsByFullNameIgnoreCaseAndCountryIgnoreCase(
                player.getFullName().trim(),
                player.getCountry().trim())) {
            throw new IllegalArgumentException("This player already exists");
        }

        player.setFullName(player.getFullName().trim());
        player.setCountry(player.getCountry().trim());

        return playerRepository.save(player);
    }

    // Update an existing player
    @Transactional
    public Player updatePlayer(Long id, Player updatedPlayer) {

        Player existingPlayer = getPlayerById(id);

        if (updatedPlayer.getFullName() == null ||
            updatedPlayer.getFullName().isBlank()) {
            throw new IllegalArgumentException("Player name is required");
        }

        existingPlayer.setFullName(updatedPlayer.getFullName().trim());
        existingPlayer.setCountry(updatedPlayer.getCountry());
        existingPlayer.setAge(updatedPlayer.getAge());
        existingPlayer.setPhotoUrl(updatedPlayer.getPhotoUrl());
        existingPlayer.setPrimaryRole(updatedPlayer.getPrimaryRole());
        existingPlayer.setSecondaryRole(updatedPlayer.getSecondaryRole());
        existingPlayer.setBattingStyle(updatedPlayer.getBattingStyle());
        existingPlayer.setBowlingStyle(updatedPlayer.getBowlingStyle());
        existingPlayer.setPlayerCategory(updatedPlayer.getPlayerCategory());
        existingPlayer.setBasePrice(updatedPlayer.getBasePrice());
        existingPlayer.setPlayedInIpl2026(updatedPlayer.getPlayedInIpl2026());
        existingPlayer.setFirstIplSeason(updatedPlayer.getFirstIplSeason());
        existingPlayer.setLastIplSeason(updatedPlayer.getLastIplSeason());
        existingPlayer.setOriginalFranchise(updatedPlayer.getOriginalFranchise());
        existingPlayer.setAuctionNumber(updatedPlayer.getAuctionNumber());
        existingPlayer.setAuctionGroup(updatedPlayer.getAuctionGroup());
        existingPlayer.setIsMarquee(updatedPlayer.getIsMarquee());
        existingPlayer.setIsProtected(updatedPlayer.getIsProtected());
        existingPlayer.setMatches(updatedPlayer.getMatches());
        existingPlayer.setRuns(updatedPlayer.getRuns());
        existingPlayer.setWickets(updatedPlayer.getWickets());
        existingPlayer.setBattingAverage(updatedPlayer.getBattingAverage());
        existingPlayer.setStrikeRate(updatedPlayer.getStrikeRate());
        existingPlayer.setEconomyRate(updatedPlayer.getEconomyRate());
        existingPlayer.setActive(updatedPlayer.getActive());

        return playerRepository.save(existingPlayer);
    }

    // Delete a player
    @Transactional
    public void deletePlayer(Long id) {
        Player player = getPlayerById(id);
        playerRepository.delete(player);
    }
}

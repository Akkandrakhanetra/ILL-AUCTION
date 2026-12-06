
package com.illauction.controller;

import com.illauction.entity.Player;
import com.illauction.service.PlayerService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/players")
@CrossOrigin(origins = "http://localhost:5173")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping
    public List<Player> getAllPlayers() {
        return playerService.getAllPlayers();
    }

    @GetMapping("/{id}")
    public Player getPlayerById(@PathVariable Long id) {
        return playerService.getPlayerById(id);
    }

    @GetMapping("/search")
    public List<Player> searchPlayers(@RequestParam String name) {
        return playerService.searchPlayers(name);
    }

    @GetMapping("/ipl-2026")
    public List<Player> getIpl2026Players() {
        return playerService.getIpl2026Players();
    }


    @GetMapping("/marquee")
    public List<Player> getMarqueePlayers() {
        return playerService.getMarqueePlayers();
    }

    @PostMapping
    public Player createPlayer(@RequestBody Player player) {
        return playerService.createPlayer(player);
    }

    @PutMapping("/{id}")
    public Player updatePlayer(
        @PathVariable Long id,
        @RequestBody Player player
    ) {
        return playerService.updatePlayer(id, player);
    }

    @DeleteMapping("/{id}")
    public String deletePlayer(@PathVariable Long id) {
        playerService.deletePlayer(id);
        return "Player deleted successfully";
    }
}


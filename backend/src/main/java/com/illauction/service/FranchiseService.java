package com.illauction.service;

import com.illauction.entity.Franchise;
import com.illauction.repository.FranchiseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FranchiseService {

    private final FranchiseRepository franchiseRepository;

    public FranchiseService(FranchiseRepository franchiseRepository) {
        this.franchiseRepository = franchiseRepository;
    }

    @Transactional
    public void initializeFranchises() {

        List<Franchise> franchises = List.of(
            new Franchise("Mumbai Indians", "MI"),
            new Franchise("Chennai Super Kings", "CSK"),
            new Franchise("Royal Challengers Bengaluru", "RCB"),
            new Franchise("Kolkata Knight Riders", "KKR"),
            new Franchise("Rajasthan Royals", "RR"),
            new Franchise("Sunrisers Hyderabad", "SRH"),
            new Franchise("Delhi Capitals", "DC"),
            new Franchise("Punjab Kings", "PBKS"),
            new Franchise("Gujarat Titans", "GT"),
            new Franchise("Lucknow Super Giants", "LSG")
        );

        for (Franchise franchise : franchises) {
            if (!franchiseRepository.existsByShortName(franchise.getShortName())) {
                franchiseRepository.save(franchise);
            }
        }
    }

    public List<Franchise> getAllFranchises() {
        return franchiseRepository.findAll();
    }
}

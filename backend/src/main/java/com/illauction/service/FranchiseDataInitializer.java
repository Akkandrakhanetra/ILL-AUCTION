package com.illauction.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class FranchiseDataInitializer implements CommandLineRunner {

    private final FranchiseService franchiseService;

    public FranchiseDataInitializer(FranchiseService franchiseService) {
        this.franchiseService = franchiseService;
    }

    @Override
    public void run(String... args) {
        franchiseService.initializeFranchises();
        System.out.println("ILL AUCTION: Franchise initialization completed!");
    }
}

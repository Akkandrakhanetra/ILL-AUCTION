package com.illauction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class IllAuctionApplication {

	public static void main(String[] args) {
		SpringApplication.run(IllAuctionApplication.class, args);
	}

}

# ILL AUCTION — COMPLETE PROJECT HANDOVER

I am building a full-stack IPL-style cricket auction simulator called **ILL AUCTION**.

**Tagline:** THE BATTLE FOR THE BEST XI.

I am a beginner in coding. Please guide me step by step, with exact commands and complete code. Give me only one step at a time and wait for my confirmation or output before moving to the next step. Be careful with every detail. Do not rush or skip steps.

## 1. Project vision

Build a professional cricket auction simulator with:
- 10 cricket franchises.
- Human managers and intelligent AI managers.
- Private auction rooms and quick auctions.
- Live bidding with a 15-second timer.
- Player database and 50-player marquee list.
- RTM cards and unsold player rounds.
- AI bidding strategies and secret AI target prices.
- Squad management and Playing XI selection.
- Team combination analysis.
- Full tournament simulation, including playoffs and awards.
- Admin panel to manage players, teams, auction rules and rooms.

This is an independent simulator. Do not claim official IPL/BCCI affiliation.

## 2. Confirmed auction rules

| Setting | Value |
|---|---|
| Starting purse | ₹120 Crore per franchise |
| RTM cards | 2 per team |
| Bid timer | 15 seconds |
| Squad minimum | 18 |
| Squad maximum | 25 |
| Overseas squad maximum | 8 |
| Overseas players in Playing XI | 4 |
| Human-controlled franchises | Maximum 9 |
| AI franchises | All remaining franchises |
| Minimum AI franchises | 1 |
| Unsold players | One final round |
| Player groups | Batting, bowling, all-rounders |

If 4 humans participate, 6 franchises are AI-controlled. If 9 humans participate, 1 franchise is AI-controlled.

## 3. Franchises

1. Mumbai Indians (MI)
2. Chennai Super Kings (CSK)
3. Royal Challengers Bengaluru (RCB)
4. Kolkata Knight Riders (KKR)
5. Rajasthan Royals (RR)
6. Sunrisers Hyderabad (SRH)
7. Delhi Capitals (DC)
8. Punjab Kings (PBKS)
9. Gujarat Titans (GT)
10. Lucknow Super Giants (LSG)

## 4. AI requirements

AI managers must make intelligent, competitive decisions based on:
- Remaining purse.
- Squad composition and vacancies.
- Batting, bowling and all-rounder requirements.
- Overseas limits.
- Player quality and value.
- Other teams' budgets and bidding behaviour.

Different AI personalities can include aggressive, tactical, analytical, budget-conscious and risk-taking.

AI must follow the same auction rules as human managers and must have a genuine chance to win.

**Secret AI target prices:** Admin can configure private target prices for selected players, such as ₹12 Cr, ₹18 Cr, ₹15 Cr and ₹10 Cr. These values must remain entirely backend-only and must never be exposed in frontend responses, APIs or player details. AI can stop before reaching its target based on strategy. The target is not automatically a guaranteed minimum sale price.

## 5. Technology stack

Frontend:
- React + Vite
- Tailwind CSS v4
- Lucide React
- Recharts
- Axios
- React Router

Backend:
- Java 17
- Spring Boot 4.2.0
- Spring Data JPA
- Spring Security
- JWT (to be implemented)
- PostgreSQL 17
- WebSocket
- Backend AI decision engine

Tools:
- VS Code
- Safari
- Git/GitHub
- macOS on MacBook Neo

## 6. Project location

Main folder:

`~/Downloads/ILL-AUCTION`

Structure:

```text
ILL-AUCTION/
├── frontend/
├── backend/
├── database/
└── documentation/
```

Open project in VS Code:

```bash
open -a "Visual Studio Code" ~/Downloads/ILL-AUCTION
```

The `code` terminal command is unavailable on my Mac, so use the command above.

## 7. Frontend progress

React + Vite project has been created successfully.

Installed dependencies include:
- React
- Vite
- Tailwind CSS v4
- lucide-react
- recharts
- axios
- react-router-dom

The homepage is already built with:
- Dark navy and gold premium theme.
- Navigation bar.
- Hero section.
- Franchise section with all 10 teams.
- Features and auction rules.
- Footer.
- Responsive mobile menu.
- Interactive modal flows.

Three frontend flows were tested in Safari:
1. Quick Auction — choose 1–9 human managers; remaining franchises become AI.
2. Create Private Room — choose 2–9 human managers; room code is generated automatically.
3. Join Private Room — enter an existing room code.

Important UX rule: Creating a room must NOT ask the user to enter a room code. Only joining a room should ask for one.

These flows are currently frontend demonstrations. They are not yet connected to the backend.

Frontend builds have succeeded.

## 8. Backend progress

Spring Boot project created using Spring Initializr.

Configuration:
- Group: `com.illauction`
- Artifact: `ill-auction`
- Package: `com.illauction`
- Java: 17
- Maven
- PostgreSQL driver
- Spring WebMVC
- Spring Data JPA
- Spring Security
- Validation
- WebSocket
- Lombok

### PostgreSQL setup

PostgreSQL 17.12 is installed and running through Homebrew.

Database created:

`ill_auction`

Application role:

`illauction_app`

The application role has database privileges and a password configured. Never ask me to paste my database password into chat.

The existing database `customer_support_db` is unrelated. Do not modify it.

MySQL setup was abandoned. Do not return to MySQL.

### application.properties

File:

`backend/src/main/resources/application.properties`

Current contents:

```properties
spring.application.name=ill-auction

# PostgreSQL Database Configuration
spring.datasource.url=jdbc:postgresql://localhost:5432/ill_auction
spring.datasource.username=illauction_app
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=org.postgresql.Driver

# Hibernate / JPA Configuration
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

# Server Configuration
server.port=8080
```

The database password is supplied using the environment variable `DB_PASSWORD`.

When starting the backend in a new terminal session, configure it with:

```bash
read -s "DB_PASSWORD?Enter your PostgreSQL password: "
echo
export DB_PASSWORD
```

Then run:

```bash
cd ~/Downloads/ILL-AUCTION/backend
mvn spring-boot:run
```

Keep the terminal running while testing the backend.

### Current backend Java files

`backend/src/main/java/com/illauction/IllAuctionApplication.java`

Standard Spring Boot application entry point.

`backend/src/main/java/com/illauction/controller/HealthController.java`

```java
package com.illauction.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> healthCheck() {
        return Map.of(
            "status", "UP",
            "application", "ILL AUCTION",
            "message", "Backend is running successfully!"
        );
    }
}
```

`backend/src/main/java/com/illauction/config/SecurityConfig.java`

```java
package com.illauction.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/health").permitAll()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form.permitAll();

        return http.build();
    }
}
```

Note: Check the actual file in VS Code before changing it. If the closing parenthesis in the `formLogin` line is missing in the copied version, the correct line is:

```java
.formLogin(form -> form.permitAll());
```

## 9. Backend test — SUCCESS

Backend started successfully. Spring Boot connected to PostgreSQL and started Tomcat on port 8080.

I opened:

`http://localhost:8080/api/health`

Safari returned:

```json
{
  "message": "Backend is running successfully!",
  "application": "ILL AUCTION",
  "status": "UP"
}
```

This confirms:
- Spring Boot works.
- PostgreSQL connection works.
- Health API works.
- Security configuration permits the health endpoint.

The backend is now working.

## 10. Current exact stopping point

We are beginning the **Franchise Management System**.

The immediate next task is to create the `entity` package.

Location:

`backend/src/main/java/com/illauction/`

I was instructed to create this folder:

`entity`

Expected structure:

```text
com.illauction
├── config
├── controller
├── entity
└── IllAuctionApplication.java
```

I have opened a second VS Code terminal and entered:

```bash
cd ~/Downloads/ILL-AUCTION/backend
```

The terminal is already in the correct folder.

**I have not yet confirmed that the `entity` folder has been created.**

### What to do next

Continue from exactly this point.

First, ask me to create the `entity` folder in VS Code if it has not been created. Wait for my confirmation.

Then build the Franchise entity and repository, and later create APIs to store and retrieve all 10 franchises from PostgreSQL.

Do not jump ahead.

## 11. Important instructions for helping me

1. I am a beginner. Explain where to click and where to paste code.
2. Give exact terminal commands.
3. Tell me whether to use the existing terminal or open another one.
4. Give complete file contents when creating or replacing code.
5. Give only one step at a time.
6. Wait for my confirmation or output before continuing.
7. Never ask me to reveal passwords.
8. Do not repeat troubleshooting steps that have already failed.
9. Be careful about frontend UX. Think through every flow before implementing it.
10. When testing, tell me the exact URL and expected output.
11. Keep the backend terminal running when needed.
12. Preserve the existing project and do not overwrite working files unnecessarily.
13. Do not assume something succeeded merely because I typed a command. Ask for output when needed.
14. Keep the development professional and production-oriented, not just a basic demo.

**Continue building ILL AUCTION from the exact stopping point above.**
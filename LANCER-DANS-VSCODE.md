# Lancer TicketFlow (étapes 00 à 02) dans VS Code

## 1. Prérequis
- JDK 21 : `java -version` doit afficher 21
- VS Code : à l'ouverture du dossier, accepte les extensions recommandées (Java, Spring Boot, Docker, REST Client)
- Docker Desktop (optionnel, pour la partie Compose)

## 2. Ouvrir le projet
Dézippe `ticketflow.zip`, puis dans VS Code : Fichier > Ouvrir le dossier… > `ticketflow`.
Attends la fin de l'import Maven (indicateur Java en bas à gauche).

## 3. Compiler et lancer les tests
Terminal VS Code (Ctrl+`) :
- Windows : `.\mvnw.cmd clean verify`
- macOS / Linux : `chmod +x mvnw` puis `./mvnw clean verify`

Attendu : `BUILD SUCCESS` (7 tests customer-service, 4 tests api-gateway).

## 4. Lancer les services
Onglet « Exécuter et déboguer » (Ctrl+Shift+D) > **TicketFlow : tout lancer** > ▶
- customer-service : http://localhost:8081
- api-gateway : http://localhost:8080

En ligne de commande (deux terminaux) :
- `./mvnw -pl services/customer-service spring-boot:run`
- `./mvnw -pl services/api-gateway spring-boot:run`

## 5. Tester
Ouvre `requests.http` et clique sur **Send Request** au-dessus de chaque requête.

## 6. Avec Docker (optionnel)
```
cd infra
docker compose up --build
```

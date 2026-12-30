# DriveDesk

DriveDesk je desktop aplikacija namijenjena autoškoli **INSTRUKTORICA AMILA**. Cilj aplikacije je digitalizacija evidencije kandidata, instruktora, časova vožnje, uplata i ispita.

## Tehnologije

- Java 25
- JavaFX
- FXML
- CSS
- Maven
- MySQL (baza podataka)

## Struktura projekta

```text
DriveDesk/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── ba/unze/drivedesk/
│   │   │       ├── controller/
│   │   │       ├── model/
│   │   │       ├── dao/
│   │   │       ├── service/
│   │   │       └── util/
│   │   └── resources/
│   │       └── ba/unze/drivedesk/
│   │           ├── css/
│   │           └── images/
│   └── test/
├── pom.xml
└── README.md
```

## Opis paketa

- **controller** – upravljanje ekranima i korisničkim interfejsom.
- **model** – klase koje predstavljaju podatke aplikacije.
- **dao** – pristup bazi podataka i izvršavanje SQL operacija.
- **service** – poslovna logika aplikacije.
- **util** – pomoćne klase i funkcije.
- **css** – stilizovanje izgleda aplikacije.
- **images** – slike, logotipi i ikone.

## Pokretanje projekta

1. Preuzeti ili klonirati projekat sa GitHub-a.
2. Otvoriti projekat u IntelliJ IDEA.
3. Sačekati da Maven preuzme potrebne zavisnosti.
4. Pokrenuti aplikaciju preko JavaFX konfiguracije.

## Baza podataka i testovi

- Za već postojeću bazu `drivedesk_db`, izvršiti `database/17_candidate_management.sql` i `database/18_lesson_details.sql` u MySQL Workbench-u prije pokretanja `mvnw.cmd test`. Skripte se mogu sigurno ponovo izvršiti i dodaju kolone koje koriste DAO sloj i integracioni testovi.
- Za novu bazu izvršiti sve SQL skripte iz `database` direktorija abecednim redoslijedom, kao što radi CI pipeline.
- Za testove je potrebno postaviti `DB_URL`, `DB_USER` i `DB_PASSWORD` za MySQL bazu.

## Razvojni tim

DriveDesk razvija tim od tri člana u okviru studentskog projekta.


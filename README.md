# 🥬 VeggieProfit

![Java 21](https://img.shields.io/badge/Java-21-E76F00)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-26734D)
![MySQL 8.4](https://img.shields.io/badge/MySQL-8.4-4479A1)
![Maven](https://img.shields.io/badge/Apache_Maven-C71A36)

**VeggieProfit** je desktopová aplikácia pre majiteľa malej predajne ovocia a zeleniny.
Po každej dodávke a predaji aktualizuje stav zásob. Majiteľ vidí, čo treba doobjednať,
ktoré produkty sa predávajú najviac a koľko zarobil po odpočítaní výdavkov.

Každý používateľ má vlastné produkty, dodávateľov, predaje a výdavky.
Rozhranie je v slovenčine. Množstvá sa zadávajú v kilogramoch a ceny v eurách.

## Spustenie

Potrebujete **JDK 21**, **Maven** a **Docker s Docker Compose**.
Vo Windows najprv spustite Docker Desktop. Príkazy zadávajte v priečinku s [pom.xml](pom.xml).

### 1. Spustite databázu

```bash
docker compose up -d db
docker compose logs -f db
```

Keď sa vo výpise zobrazí `ready for connections` s portom `3306`, stlačte **Ctrl+C**.
Ukončíte tým sledovanie výpisu. MySQL zostane spustený na adrese `localhost:3307`.
Pri prvom spustení sa tabuľky vytvoria automaticky zo súboru [init.sql](init.sql).

### 2. Spustite aplikáciu v IntelliJ IDEA

1. Otvorte projekt cez `pom.xml` a počkajte, kým Maven načíta závislosti.
2. V nastaveniach projektu vyberte **JDK 21** ako **Project SDK**.
3. Otvorte [Launcher.java](src/main/java/sk/upjs/veggieprofit/Launcher.java) a kliknite na zelenú šípku pri metóde `main`.

Aplikáciu môžete spustiť aj priamo z terminálu príkazom `mvn clean javafx:run`.

### 3. Vytvorte si účet

Kliknite na **Nemáte účet? Zaregistrujte sa**. Zvoľte si jedinečné používateľské meno
a heslo s aspoň ôsmimi znakmi vrátane veľkého a malého písmena, číslice a špeciálneho znaku.
Po prihlásení začnite v časti **Dodávky**, kde pridáte dodávateľa aj prvý produkt.

Po ukončení aplikácie môžete databázu zastaviť príkazom `docker compose stop db`.
Pri ďalšom spustení použite `docker compose up -d db`. Uložené údaje zostanú zachované.

## Funkcie aplikácie

| Obrazovka | Čo umožňuje |
| --- | --- |
| **Domov** | Zobrazuje produkty so zásobou pod minimom a množstvo, ktoré treba doobjednať. |
| **Produkty** | Umožňuje spravovať kategórie, meniť predajné ceny a minimálne zásoby, deaktivovať produkty a odpísať tovar. |
| **Dodávky** | Eviduje dodávateľov a prijatý tovar. Pri každej dodávke prepočíta váženú priemernú nákupnú cenu. |
| **Predaje** | Načíta cenu z katalógu, spočíta hodnotu košíka a pred uložením overí dostupné množstvo. |
| **Výdavky** | Umožňuje pridávať a upravovať prevádzkové výdavky a spravovať ich kategórie. |
| **Analytika** | Zobrazuje tržby, hrubý a čistý zisk, výdavky podľa kategórií a 10 najpredávanejších produktov podľa hmotnosti za zvolené obdobie. |

Pri odpise cez **Produkty → Odpísať** aplikácia odpíše celú zostávajúcu zásobu produktu.
Jej nákupnú hodnotu zaeviduje ako výdavok **Odpis tovaru**. Tento záznam sa nedá ručne upraviť.

## Príklad prvého predaja

1. V časti **Dodávky** pridajte dodávateľa. Cez **+ Nový produkt** vytvorte jablká s predajnou cenou **2,50 €/kg** a minimálnou zásobou **15 kg**.
2. Uložte dodávku **20 kg** jabĺk po **1,50 €/kg**. V časti **Predaje** predajte **8 kg**.
3. V časti **Výdavky** zaevidujte **3 €** za energie. Pri všetkých záznamoch ponechajte dnešný dátum.

Na sklade zostane **12 kg** jabĺk. Na hlavnej obrazovke sa zobrazí, že treba doobjednať **3 kg**.
Tržby sú **20 €**. Nákupná hodnota predaných jabĺk je **12 €**, takže hrubý zisk je **8 €**.
Po odpočítaní výdavku za energie ukáže **Analytika** čistý zisk **5 €**.

## Štruktúra projektu

| Časť | Obsah |
| --- | --- |
| [controller](src/main/java/sk/upjs/veggieprofit/controller) a [resources](src/main/resources) | JavaFX kontroléry, rozloženie okien vo FXML a štýly CSS |
| [entity](src/main/java/sk/upjs/veggieprofit/entity) | Dátové objekty pre produkty, dodávky, predaje a výdavky |
| [service](src/main/java/sk/upjs/veggieprofit/service) | Overovanie vstupov, výpočty a transakcie |
| [dao](src/main/java/sk/upjs/veggieprofit/dao) | Prístup k databáze MySQL cez Spring JDBC |
| [Factory.java](src/main/java/sk/upjs/veggieprofit/Factory.java) a [docker-compose.yaml](docker-compose.yaml) | Pripojenie aplikácie k databáze a konfigurácia kontajnera MySQL |

## Testy

So spusteným Dockerom zadajte v koreňovom priečinku projektu `mvn test`.
[Testy DAO a služieb](src/test/java/sk/upjs/veggieprofit) používajú JUnit 5.
Testcontainers pre ne spustí samostatnú databázu MySQL 8.4, takže údaje v aplikácii zostanú nezmenené.

## Autori

**Volodymyr Mykytenko** a **Vladyslav Momot**

Semestrálny projekt z predmetu **Programovanie, algoritmy, zložitosť 1C** na Univerzite Pavla Jozefa Šafárika v Košiciach.

[Licencia The Unlicense](LICENSE)

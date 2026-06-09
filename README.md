# HabitTracker

Android aplikacija za sledenje vsakodnevnim navadam. Uporabnik si ustvari poljubne
navade, jih vsak dan beleži in skozi statistiko spremlja svoj napredek. Vključen je tudi
preprost Pomodoro časovnik za zbrano delo.

Aplikacija je napisana v Javi, podatki se shranjujejo lokalno na napravi (Room / SQLite),
zato deluje povsem brez internetne povezave.

## Funkcionalnosti

- **Dve vrsti navad:**
  - *navadne* – opravljeno / neopravljeno (npr. telovadba, branje),
  - *merljive* – z vrednostjo in enoto (npr. 2000 ml vode, 30 strani).
- **Vsakodnevno beleženje** – navadne navade odkljukaš, pri merljivih vpišeš vrednost
  (lahko vneseš trenutno vrednost ali ji samo prišteješ).
- **Tedenski cilj** za vsako navado (npr. 5× na teden).
- **Razvrščanje navad** z vlečenjem in izbira barve iz palete.
- **Statistika posamezne navade:**
  - trenutni in najdaljši niz dni,
  - ocena uspešnosti v odstotkih,
  - stolpčni graf po dnevih, tednih, mesecih ali letih,
  - stolpci so obarvani glede na to, ali je bil cilj dosežen.
- **Urejanje preteklih vnosov** – na dnevnem grafu klikneš posamezni stolpec in popraviš
  vnos za tisti dan.
- **Pomodoro časovnik** z nastavljivimi intervali dela in počitka. Teče v ozadju
  neodvisno od prikazanega zaslona in ob koncu faze pošlje obvestilo (klik na obvestilo
  odpre časovnik).
- **Nastavitve:** izbira teme (svetlo / temno / sistem) in mesto dodajanja novih navad
  (na vrh ali dno seznama).
- **Temni način** je podprt po celotni aplikaciji.

## Zgradba aplikacije

Aplikacija ima dve aktivnosti:

- `MainActivity` – glavni zaslon s spodnjo navigacijo. Vsebuje izmenjujoče se fragmente:
  seznam navad, statistiko, urejanje navade in Pomodoro.
- `SettingsActivity` – ločen zaslon z nastavitvami, ki se odpre prek menija s tremi
  pikami (⋮) na glavnem zaslonu.

Glavni gradniki:

- **Podatkovni sloj (Room):** razreda `Habit` in `HabitEntry` predstavljata tabeli v bazi,
  dostop do njiju pa poteka prek vmesnikov `HabitDao` in `HabitEntryDao`. Vsaka navada
  ima svoje vnose – en vnos na dan.
- **Seznam navad:** `HabitsFragment` z `RecyclerView` in `HabitAdapter`.
- **Statistika:** `StatsFragment` (grafi, izračun nizov in ocene).
- **Pomodoro:** `PomodoroEngine` je singleton, ki hrani stanje časovnika in teče skozi cel
  življenjski cikel aplikacije; `PomodoroFragment` ga samo prikazuje.
- **Nastavitve** se hranijo v `SharedPreferences` (razred `AppPrefs`).

Vse poizvedbe v bazo tečejo v ločeni niti (`DatabaseClient.databaseExecutor`), rezultati
pa se vrnejo na glavno nit – tako se uporabniški vmesnik ne zatika.

## Tehnologije

- Java
- Android SDK (`minSdk 28`, `targetSdk 36`)
- Room 2.7.0 – lokalna podatkovna baza
- Material Components (Material 3)
- MPAndroidChart 3.1.0 – grafi
- ViewBinding
- RecyclerView, ConstraintLayout, Fragmenti

## Struktura projekta

```
si.uni_lj.fe.tnuv.habittracker
├── MainActivity              glavni zaslon, navigacija
├── SettingsActivity          zaslon z nastavitvami
├── HabitsFragment            seznam navad
├── StatsFragment             statistika navade
├── HabitSettingsFragment     urejanje navade
├── PomodoroFragment          Pomodoro časovnik (prikaz)
├── SettingsFragment          vsebina nastavitev
├── PomodoroEngine            logika časovnika (singleton)
├── NotificationHelper        obvestila časovnika
├── ColorPickerHelper         izbirnik barv
├── AppPrefs                  ključi za nastavitve
├── ui.habits
│   ├── HabitAdapter          prikaz vrstic v seznamu
│   └── HabitWithEntry        navada + današnji vnos
└── data.local
    ├── db    (AppDatabase, DatabaseClient)
    ├── dao   (HabitDao, HabitEntryDao)
    └── entity (Habit, HabitEntry)
```

## Zagon

1. Odpri projekt v Android Studiu.
2. Počakaj, da se zaključi Gradle sync.
3. Izberi napravo ali emulator z Androidom 9 (API 28) ali novejšim.
4. Zaženi aplikacijo z gumbom **Run**.

Ob prvem zagonu je seznam navad prazen – prvo navado dodaš z gumbom **+** na glavnem
zaslonu.

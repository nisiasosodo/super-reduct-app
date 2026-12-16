# *SuperReduct*  - Indukcja super-reduktów z rozproszonych tablic decyzyjnych

Aplikacja webowa zrealizowana w ramach pracy inżynierskiej, służąca do indukcji super-reduktów, za pomocą algorytmu **G₀** dla rozproszonych tablic decyzyjnych, powstałych w wyniku podziału horyzontalnego, symulujących dane rozproszone.

---

## Główne funkcjonalności

1. **Wczytywanie i oczyszczanie tablicy wejściowej (`.csv`)**
   * Interfejs *Drag & Drop* z walidacją formatu pliku po stronie klienta.
   * Automatyczne kodowanie atrybutów warunkowych jako `f₁, ..., fₘ` oraz atrybutu decyzyjnego jako `d`.
   * Wykrywanie i usuwanie duplikatów oraz grup obiektów, powodujących niespójność tablicy.
   * Weryfikacja degeneracji tablicy (sprawdzenie, czy w zbiorze występuje więcej niż jedna klasa decyzyjna) oraz podgląd pierwszych wierszy tablicy.

2. **Podział horyzontalny tablicy wejściowej na podtablice (`D₁, ..., Dₙ`)**
   * Możliwość wyboru liczby podtablic `n`, procentowego udziału wierszy oraz ziarna generatora liczb pseudolosowych (`seed`) przez użytkownika.
   * Analiza charakterystyki każdej podtablicy: liczba obiektów, rozkład klas decyzyjnych oraz liczba par rozróżnialnych `|Q(Dⱼ)|`.
   * Eksport wygenerowanych podtablic do osobnych plików `.csv`.

3. **Indukcja super-reduktów algorytmem G₀ i analiza porównawcza**
   * Wyznaczanie lokalnych super-reduktów `P₁, ..., Pₙ` dla poszczególnych podtablic oraz wspólnego super-reduktu `P` dla całej tablicy rozproszonej.
   * Podgląd kolejnych iteracji algorytmu **G₀** (wybierany atrybut, liczba nowo rozróżnionych par, pozostałe pary oraz zbiór `P⁽ᵏ⁾`).
   * Porównanie liczności wspólnego super-reduktu z unią lokalnych super-reduktów.

---

## Wykorzystane technologie

* **Backend:** Java, Spring Boot, Maven Wrapper, JUnit 5
* **Frontend:** Vue 3 (Composition API), TypeScript, Vite, KaTeX

---

## Struktura repozytorium

```text
super-reduct-app/
├── backend/          # REST API, implementacja algorytmu G0 (Spring Boot)
├── frontend/         # Interfejs użytkownika (Vue 3 + TypeScript)
├── Dockerfile
└── README.md
```

---

## Instrukcja uruchomienia

### Wymagania wstępne
* **JDK 21+**
* **Node.js 18+** oraz **npm**

### 1. Uruchomienie backendu (port `8080`)

Przejdź do katalogu `backend`:

```bash
cd backend
```

* **Windows (PowerShell / CMD):**
  ```powershell
  .\mvnw.cmd spring-boot:run
  ```
* **Linux / macOS:**
  ```bash
  ./mvnw spring-boot:run
  ```
  
### 2. Uruchomienie frontendu (port `5173`)

```bash
cd frontend
npm install
npm run dev
```

Po uruchomieniu aplikacja jest dostępna w przeglądarce pod adresem `http://localhost:5173`.

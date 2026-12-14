<div align="center">

<br/>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/logo-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/logo-light.svg">
  <img alt="ClassroomBooker" src="docs/assets/logo-light.svg" height="76">
</picture>

<br/>

Desktop application for managing university classrooms, faculty and conflict-free room bookings.

[![Java 8](https://img.shields.io/badge/Java-8%20(JavaFX)-0F172A?style=flat-square&logo=openjdk&logoColor=white)](#build-and-run)
[![Maven](https://img.shields.io/badge/Build-Maven-2563EB?style=flat-square&logo=apachemaven&logoColor=white)](#build-and-run)
[![JUnit 5](https://img.shields.io/badge/Tests-JUnit%205-059669?style=flat-square&logo=junit5&logoColor=white)](#testing)
[![Doxygen](https://img.shields.io/badge/Docs-Doxygen-64748B?style=flat-square)](#documentation)

</div>

---

## Overview

Project developed for the **Software Engineering** course at the **University of Salerno** (DIEM, B.Sc. in Computer Engineering, A.Y. 2026/2027, **Group 17**).

| Name | GitHub |
| :--- | :--- |
| Saldutti Flavia | [@fsaldutti](https://github.com/fsaldutti) |
| La Marca Francesco Maria | [@cescolamarca](https://github.com/cescolamarca) |
| Picariello Vincenzo Maria | [@vpicariello](https://github.com/vpicariello) |
| Simonetti Michele | [@Michele-stack](https://github.com/Michele-stack) |

---

## Key features

All operations are performed offline through a JavaFX graphical interface, with automatic persistence on local binary files:

* **Classrooms:** create, edit and delete classrooms identified by an immutable code, with building, floor and capacity; list sorted by code and filterable by text, building and minimum capacity.
* **Professors:** create, edit and delete faculty members identified by their institutional email (validated against a configurable domain, `unisa.it` by default), sorted by last and first name.
* **Available rooms and single bookings:** search free classrooms on a weekday (`08:00` to `20:00`, 15-minute slots) with optional minimum capacity, and assign bookings preventing room or professor overlaps.
* **Recurring series and conflict resolution:** schedule weekly multi-day bookings across a date range; when overlaps occur, inspect all conflicts and apply suggested alternatives before saving.
* **Calendar, filters and selective deletion:** browse bookings in monthly calendar or chronological list view, filter by classroom, professor and date range, and delete single occurrences or future series entries while preserving past records.

---

## Architecture

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/architecture-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/architecture-light.svg">
  <img alt="Package architecture" src="docs/assets/architecture-light.svg" width="680">
</picture>

</div>

```text
classroom-booker/
├── docs/
│   ├── assets/                 # README SVG assets (logo and package diagram)
│   ├── progettazione/          # Software design document (PDF)
│   └── requisiti/              # Software requirements specification (PDF)
├── src/
│   ├── main/java/.../          # Source code (controller, model, persistence, view)
│   ├── main/resources/styles/  # JavaFX stylesheet (app.css)
│   └── test/java/.../          # JUnit 5 test suite
├── Doxyfile                    # Doxygen configuration
└── pom.xml                     # Maven build configuration
```

---

## Build and run

**Requirements:** JDK 8 with JavaFX included (e.g. `1.8.0_441`) and Apache Maven `3.6+`.

Compile from source:

```bash
git clone https://github.com/vpicariello/classroom-booker.git
cd classroom-booker
mvn clean compile
```

Run the packaged `.jar` from **Releases**:

```bash
java -jar classroom-booker.jar
```

Or launch directly from compiled sources:

```bash
mvn compile org.codehaus.mojo:exec-maven-plugin:3.1.0:java -Dexec.mainClass="com.github.vpicariello.Main"
```

On first launch, the application creates a local `archive/` folder storing binary files for classrooms, professors, bookings and settings.

---

## Testing

Run the automated JUnit 5 unit test suite:

```bash
mvn test
```

---

## Documentation

| Document | Path |
| :--- | :--- |
| **Software requirements specification** (in Italian) | [`docs/requisiti/Specifica_dei_requisiti.pdf`](docs/requisiti/Specifica_dei_requisiti.pdf) |
| **Software design document** (in Italian) | [`docs/progettazione/Documento_di_progettazione.pdf`](docs/progettazione/Documento_di_progettazione.pdf) |
| **API reference** (Doxygen) | Generated in `docs/doxygen/html/index.html` |

Generate the Doxygen API documentation from the repository root:

```bash
doxygen Doxyfile
```


# ClassroomBooker


## Overview

Desktop application designed to simplify classroom management and booking scheduling to avoid overlapping sessions and timetable conflicts.

> **Course:** Software Engineering  
> **University:** University of Salerno  
> **Academic Year:** 2026/2027  
> **Group:** 17  
> **Participants:**
> * La Marca Francesco Maria — *(0612710880)*
> * Picariello Vincenzo Maria — *(0612710723)*
> * Saldutti Flavia — *(0612710372)*
> * Simonetti Michele — *(0612711033)*

---


## Key Features

Accessible entirely through the **GUI**, the system provides:

- **Classroom management:** Add, edit, and view university classrooms along with their attributes (e.g., name, capacity, building,).
- **Professor management:** Add, update, and search professors and their booking requests.
- **Single bookings:** Create and manage bookings for a classroom on a specific date and time slot, assigning the responsible faculty member.
- **Recurring bookings:** Schedule repeated bookings over time (e.g., weekly across a period or semester) for recurring lectures, lab sessions, or office hours, with availability checks.

---

## Installation and Running

Requirements: Java 8u441 or earlier.

Download the latest version from Releases and place it in a folder. Run the `.jar` file. The GUI will open and a folder will be created containing the settings file and binary files storing booking, faculty, and classroom data.

## Documentation

Generate the project documentation with Doxygen from the repository root:

```bash
doxygen Doxyfile
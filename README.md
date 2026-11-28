# CampusSpace — Lab & Lecture Hall Reservation System

**CampusSpace** is a native Android application built in **Kotlin** using **XML Layouts with ViewBinding**, **Material Design 3**, **Jetpack Navigation Component**, and an embedded **SQLite** database. It enables students, lecturers, and coordinators to authenticate, browse lab and lecture hall schedules, inspect room details, create conflict-free bookings, receive local reminder notifications, and export sessions to the device calendar.

---

## 📱 Overview

| **Platform** | Android (min SDK 24, target SDK 37) |
|--------------|-------------------------------------|
| **Language** | Kotlin 1.9+ |
| **UI Framework** | XML Layouts + ViewBinding |
| **Theme** | Material Design 3 (`Theme.Material3.DayNight.NoActionBar`) with light and dark modes |
| **Navigation** | Single-activity with `NavHostFragment` and Jetpack Navigation |
| **Database** | Embedded SQLite via `SQLiteOpenHelper` (3 tables: users, venues, reservations) |
| **Architecture** | Clean OOP: Models → Validation → Repository → SQLite Persistence |
| **Notifications** | Local reminders with Android 13+ `POST_NOTIFICATIONS` permission |

---

## 🧭 Navigation Flow

The app uses a single-activity pattern with `MainActivity` hosting a `NavHostFragment`. Authentication flows pop the back stack upon successful login/register.

**Key Screens:**
1. **WelcomeFragment** — App title, feature summary, Log In / Register
2. **LoginFragment** — User ID + Password authentication with inline validation
3. **RegisterFragment** — Create Student/Lecturer/Coordinator profiles in SQLite
4. **DashboardFragment** — Summary stats, search, category/date filters, schedule cards with Check buttons
5. **ReservationDetailFragment** — Venue info, equipment, status badges, Reserve/Cancel/Approve, Reminders, Calendar export
6. **CreateReservationFragment** — Date/time pickers, venue selection, conflict-detection booking
7. **ForgotPasswordFragment** — Verify User ID & Email, reset password

**Toolbar:** Always shows "CampusSpace" title; logout action visible on Dashboard/ReservationDetail/Create; theme toggle always available.

---

## 🖥️ Screen Summary

| # | Screen | Key Elements |
|---|--------|-------------|
| 1 | **Welcome** (`fragment_welcome.xml`) | Hero card, feature card, Log In / Register buttons |
| 2 | **Login** (`fragment_login.xml`) | TextInputLayout fields, password toggle, demo credential chips (STU202401 / LEC1001 / ADM001) |
| 3 | **Register** (`fragment_register.xml`) | Full name, email, department, role, confirm password |
| 4 | **Dashboard** (`fragment_dashboard.xml`) | Stats banner (total/open/mine), search bar, category chips (All/Labs/Halls/My Bookings/Open Slots), date filters (All/Today/Tomorrow/Pick), RecyclerView schedule cards, FAB "Book Venue" |
| 5 | **Reservation Detail** | Capacity, equipment chips, course/lecturer metadata, Reserve/Cancel/Approve, Send Reminder, Add to Calendar |
| 6 | **Create Reservation** | Venue AutoComplete, MaterialDatePicker, MaterialTimePicker, automatic time-overlap conflict detection |

---

## 🏗️ Architecture & Key Files

```
app/src/main/java/com/example/lablecturehallreservationsystem/
├── model/          → User, Venue, Reservation entities + enums (UserRole, VenueType, ReservationStatus, DashboardFilter)
├── validation/     → AuthValidator.kt, PasswordHasher.kt (SHA-256)
├── data/           → ReservationDbHelper.kt (SQLiteOpenHelper, 3 tables), ReservationRepository.kt
├── ui/             → All Fragments + ReservationAdapter
├── navigation/     → nav_graph.xml
└── notifications/  → NotificationHelper.kt (channels, permissions, reminders)
```

**Database Schema (`reservation_db`):**
- `users` — user_id (PK), full_name, email, role, password_hash, created_at
- `venues` — venue_code (PK), venue_name, type, building, capacity, equipment
- `reservations` — id (PK autoinc), venue_code (FK), course_code, course_title, lecturer_name, date_iso, start_time, end_time, booked_by, status, notes

**Conflict Detection:** `startTime < other.endTime && other.startTime < endTime` (interval overlap check).

---

## 🛠️ Building & Running

```bash
# Using Gradle Wrapper
cd lab-lecture-hall-reservation-system
./gradlew assembleDebug   # or: gradlew.bat assembleDebug on Windows

# Install on connected device/emulator
./gradlew installDebug

# Or open in Android Studio and click "Run ▶︎"
```

**Minimum SDK:** 24 | **Target SDK:** 37 | **Compile SDK:** 37

---

## 👥 Demo Accounts

| Role | User ID | Password |
|------|---------|----------|
| Student | STU202401 | pass123 |
| Lecturer | LEC1001 | teach123 |
| Coordinator | ADM001 | admin123 |

---

## 📦 Features

- **Authentication:** Login/Register/Forgot Password with SQLite-backed profiles
- **Reservations:** Book labs/lecture halls with automatic time-overlap conflict detection
- **Search & Filter:** Search by course/code/lecturer; filter by category (Labs/Halls/My Bookings/Open Slots) and date (All/Today/Tomorrow/Pick)
- **Status Badges:** Confirmed / Pending / Available visual indicators
- **Local Notifications:** Reminders for upcoming reservations (Android 13+ permission handling)
- **Calendar Integration:** Export reservations to device calendar via `CalendarContract.Events`
- **Theme Toggle:** Light/Dark mode switch persisted in SharedPreferences
- **Responsive UI:** Adapts from single-column phones to two-column tablets (`dashboard_columns` integer resource)
- **135+ Seed Modules:** All subject codes from Faculty of Technology Prospectus 2024-25 (Years 01-04, all semesters, all tech streams)

---

## 📸 Screenshots

<!-- Add screenshots here if desired -->
*(Screenshots can be added to `app/src/main/res/drawable` and referenced in the README)*

---

## 🛠️ Development

- **IDE:** Android Studio Ladybug / Jellyfish / Koala (AGP 9.4+)
- **Kotlin:** 1.9+ with Coroutines + Flow for async operations
- **Dependency Injection:** Manual (repository pattern, no DI framework)
- **Unit Tests:** JUnit 4 + Kotlin stdlib (models, validation, repository queries)
- **Version Control:** Git (commits tracked on `main` branch)

---

## 📄 Related Documentation

- `DESIGN_DOCUMENT.md` — Detailed design, navigation flow, UI implementation, SQLite schema
- `PRESENTATION_SCRIPT.md` — 2-minute presentation flow
- `build.gradle.kts` — Dependencies and build configuration
- `settings.gradle.kts` — Project modules

---

**Built with** ♥ for the Faculty of Technology student community.
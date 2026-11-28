# CampusSpace — Lab & Lecture Hall Reservation System
## Design Document

### 1. Overview
**CampusSpace** is a native Android application built in **Kotlin** using **XML Layouts with ViewBinding**, **Material Design 3**, **Jetpack Navigation Component**, and an embedded **SQLite** database (`SQLiteOpenHelper`). It allows students, lecturers, and coordinators to authenticate, browse lab and lecture hall schedules, inspect room & reservation details, create conflict-free bookings, receive local reminder notifications, and export sessions to the device calendar.

---

### 2. Navigation Flow
Navigation is managed by a single `MainActivity` hosting a `NavHostFragment` backed by `app/src/main/res/navigation/nav_graph.xml`.

```mermaid
flowchart TD
    W["WelcomeFragment\n(App Title, Log In / Register)"] -->|"Log In"| L["LoginFragment\n(User ID, Password, Sign In, Forgot Password)"]
    W -->|"Register"| R["RegisterFragment\n(Create Profile in SQLite)"]
    W -->|"Active Session"| D
    L -->|"Forgot Password?"| F["ForgotPasswordFragment\n(Verify ID & Email, Reset Password)"]
    L -->|"Register"| R
    L -->|"Sign In Success"| D["DashboardFragment\n(Schedules, Search, Filters, Check)"]
    R -->|"Account Created"| D
    D -->|"Tap 'Check'"| RD["ReservationDetailFragment\n(Room Info, Book/Cancel, Reminder, Calendar)"]
    D -->|"Tap '+ Book Venue'"| CR["CreateReservationFragment\n(Date/Time Pickers, Conflict Check)"]
    D -->|"Toolbar Sign Out"| W
```

- **Top-level destinations** (`WelcomeFragment`, `DashboardFragment`) are configured in `AppBarConfiguration` so the toolbar does not show an unintended Up button after login or logout.
- Logging in or registering pops the authentication back stack (`popUpTo="@id/welcomeFragment"` with `popUpToInclusive="true"`), preventing Back from returning to the login form once authenticated.

---

### 3. UI Implementation & Responsive Design
- **Theme & Dark Mode**: Built on `Theme.Material3.DayNight.NoActionBar` with custom light (`res/values/colors.xml`) and dark (`res/values-night/colors.xml`) palettes. Users can switch Light/Dark mode anytime via the toolbar action, persisted in `SharedPreferences` (`SessionManager`).
- **Responsive Phone & Tablet Support**:
  - Form screens (`Welcome`, `Login`, `Register`, `ForgotPassword`, `ReservationDetail`, `CreateReservation`) wrap content in `NestedScrollView` + `ConstraintLayout` with `app:layout_constraintWidth_max="@dimen/form_max_width"` (`480dp` on phones, `520dp` on `w600dp` / `land`, `560dp` on `w1240dp`), keeping forms readable on large screens.
  - `DashboardFragment` uses `GridLayoutManager` whose span count comes from `@integer/dashboard_columns` (`1` column on phones, `2` columns on `w600dp` tablets).
- **Screen Summary**:
  1. **Welcome Page (`fragment_welcome.xml`)**: Hero card with app title, feature summary card, **Log In** and **Register** buttons.
  2. **Login Page (`fragment_login.xml`)**: `TextInputLayout` fields for **User ID** and **Password** (with password visibility toggle), **Sign In**, **Forgot Password?**, and one-tap demo credential chips (`STU202401`, `LEC1001`, `ADM001`) for testing.
  3. **Register & Forgot Password (`fragment_register.xml`, `fragment_forgot_password.xml`)**: Full SQLite-backed registration and email-verified password reset.
  4. **Dashboard (`fragment_dashboard.xml` + `item_reservation.xml`)**: Summary stats banner, search bar, category chips (`All`, `Labs`, `Lecture Halls`, `My Bookings`, `Open Slots`), date filter chips (`All Dates`, `Today`, `Tomorrow`, `Pick Date`), schedule cards with status badges and **Check** buttons, and a **Book Venue** FAB.
  5. **Reservation Details (`fragment_reservation_detail.xml`)**: Full venue capacity, equipment chips, course/lecturer metadata, **Reserve This Slot** / **Cancel Reservation** / **Approve Booking**, **Send Reminder** (local notification), and **Add to Calendar** (`CalendarContract.Events`).

---

### 4. Object-Oriented Architecture & SQLite Schema
- **`model/Models.kt`**: Domain entities (`User`, `Venue`, `Reservation`) and type-safe enums (`UserRole`, `VenueType`, `ReservationStatus`, `DashboardFilter`).
- **`validation/AuthValidator.kt` & `PasswordHasher.kt`**: Pure Kotlin field validation and SHA-256 password hashing.
- **`data/ReservationDbHelper.kt`**: `SQLiteOpenHelper` managing 3 relational tables (`users`, `venues`, `reservations` with foreign key constraints) and initial campus seed data.
- **`data/ReservationRepository.kt`**: Encapsulates queries, authentication, registration, password reset, and interval time-overlap conflict detection (`startTime < other.endTime && other.startTime < endTime`).
- **`notifications/NotificationHelper.kt`**: Creates notification channels and posts reservation reminders with Android 13+ `POST_NOTIFICATIONS` permission handling.

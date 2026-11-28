# CampusSpace — 2-Minute Presentation Script

**Target Duration:** ~2 minutes (~260–290 words)  
**App Name:** CampusSpace (Lab & Lecture Hall Reservation System)

---

## Slide / Demo Flow (4 Quick Segments)

1. **0:00 – 0:25 | Introduction & Problem**
   > "Hello everyone. Today I am presenting **CampusSpace**, an Android mobile application designed to simplify managing university computer labs and lecture hall reservations. Students and lecturers often struggle to check room availability or avoid double-bookings, so CampusSpace provides a clean, intuitive interface backed by a local SQLite database."

2. **0:25 – 0:55 | Welcome, Authentication & Validation**
   > "Starting on the **Welcome Page**, users see the application title and can choose to **Log In** or **Register**.  
   > On the **Login Page**, users enter their **User ID** and **Password**. Before querying SQLite, our `AuthValidator` enforces proper input rules—such as User ID format and minimum password length—and displays clear inline errors. Passwords are stored as SHA-256 hashes, and users can also reset forgotten passwords or register new Student, Lecturer, or Coordinator accounts."

3. **0:55 – 1:35 | Dashboard, Details & Extra Features**
   > "Once signed in, the **Dashboard** displays live lab and lecture hall schedules with summary statistics, real-time search, category chips, and date filtering. Each schedule card includes a **Check** button that opens the **Reservation Details** screen showing building location, seating capacity, equipment chips, and booking status. Users can reserve open slots, create new reservations with automatic time-overlap conflict detection, cancel bookings, trigger **local reminder notifications**, export sessions directly to their **device calendar**, and switch between **Light and Dark Mode**."

4. **1:35 – 2:00 | Technical Architecture & Conclusion**
   > "Technically, the app is built in **Kotlin** using **XML layouts with Material Design 3**, **ViewBinding**, and **Jetpack Navigation Component** across a responsive layout that adapts from single-column phones to two-column tablets. The codebase follows clean OOP principles separating models, validation, repository, and SQLite persistence, verified with unit tests. Thank you!"

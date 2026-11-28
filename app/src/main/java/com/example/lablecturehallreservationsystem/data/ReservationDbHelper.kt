package com.example.lablecturehallreservationsystem.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.lablecturehallreservationsystem.model.ReservationStatus
import com.example.lablecturehallreservationsystem.model.UserRole
import com.example.lablecturehallreservationsystem.model.VenueType
import com.example.lablecturehallreservationsystem.validation.PasswordHasher
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * SQLite schema manager and initial seed data provider for CampusSpace.
 */
class ReservationDbHelper(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                $COL_USER_ID TEXT PRIMARY KEY,
                $COL_FULL_NAME TEXT NOT NULL,
                $COL_EMAIL TEXT NOT NULL,
                $COL_DEPARTMENT TEXT NOT NULL,
                $COL_ROLE TEXT NOT NULL,
                $COL_PASSWORD_HASH TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_VENUES (
                $COL_VENUE_CODE TEXT PRIMARY KEY,
                $COL_VENUE_NAME TEXT NOT NULL,
                $COL_VENUE_TYPE TEXT NOT NULL,
                $COL_BUILDING TEXT NOT NULL,
                $COL_CAPACITY INTEGER NOT NULL,
                $COL_EQUIPMENT TEXT NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_RESERVATIONS (
                $COL_RES_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_VENUE_CODE TEXT NOT NULL,
                $COL_COURSE_CODE TEXT NOT NULL,
                $COL_COURSE_TITLE TEXT NOT NULL,
                $COL_LECTURER_NAME TEXT NOT NULL,
                $COL_DATE_ISO TEXT NOT NULL,
                $COL_START_TIME TEXT NOT NULL,
                $COL_END_TIME TEXT NOT NULL,
                $COL_BOOKED_BY TEXT NOT NULL,
                $COL_STATUS TEXT NOT NULL,
                $COL_NOTES TEXT NOT NULL,
                FOREIGN KEY($COL_VENUE_CODE) REFERENCES $TABLE_VENUES($COL_VENUE_CODE)
            )
            """.trimIndent()
        )

        seedUsers(db)
        seedVenues(db)
        seedReservations(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_RESERVATIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_VENUES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    private fun seedUsers(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val demoUsers = listOf(
            SeedUser(
                userId = "STU202401",
                fullName = "Amaya Perera",
                email = "stu202401@university.edu",
                department = "BICT Software Systems",
                role = UserRole.STUDENT,
                rawPassword = "pass123"
            ),
            SeedUser(
                userId = "LEC1001",
                fullName = "Dr. Kasun Silva",
                email = "lec1001@university.edu",
                department = "Department of ICT",
                role = UserRole.LECTURER,
                rawPassword = "teach123"
            ),
            SeedUser(
                userId = "ADM001",
                fullName = "Nimali Fernando",
                email = "adm001@university.edu",
                department = "Facilities & Timetabling",
                role = UserRole.COORDINATOR,
                rawPassword = "admin123"
            )
        )

        demoUsers.forEach { user ->
            val values = ContentValues().apply {
                put(COL_USER_ID, user.userId)
                put(COL_FULL_NAME, user.fullName)
                put(COL_EMAIL, user.email)
                put(COL_DEPARTMENT, user.department)
                put(COL_ROLE, user.role.name)
                put(COL_PASSWORD_HASH, PasswordHasher.sha256(user.rawPassword))
                put(COL_CREATED_AT, now)
            }
            db.insert(TABLE_USERS, null, values)
        }
    }

    private fun seedVenues(db: SQLiteDatabase) {
        val venues = listOf(
            SeedVenue(
                code = "LAB-A1",
                name = "Software Engineering Lab 01",
                type = VenueType.LAB,
                building = "Technology Block A",
                capacity = 45,
                equipment = "45 Workstations, 4K Projector, Dual-Boot Linux/Win, Gigabit LAN"
            ),
            SeedVenue(
                code = "LAB-B2",
                name = "Embedded Systems & IoT Lab",
                type = VenueType.LAB,
                building = "Engineering Block B",
                capacity = 32,
                equipment = "Oscilloscopes, ESP32/Arduino Kits, Smart Board, Soldering Stations"
            ),
            SeedVenue(
                code = "LAB-C3",
                name = "Networking & Cybersecurity Lab",
                type = VenueType.LAB,
                building = "Technology Block C",
                capacity = 36,
                equipment = "Cisco Switch Racks, Patch Panels, Isolated Sandbox PCs"
            ),
            SeedVenue(
                code = "LH-101",
                name = "Main Auditorium LH-101",
                type = VenueType.LECTURE_HALL,
                building = "Academic Wing 1",
                capacity = 180,
                equipment = "Dual Laser Projectors, PA Audio System, Lecture Capture Camera"
            ),
            SeedVenue(
                code = "LH-204",
                name = "Smart Lecture Hall 204",
                type = VenueType.LECTURE_HALL,
                building = "Academic Wing 2",
                capacity = 90,
                equipment = "Interactive Smart Display, Wireless Mic, Climate Control"
            ),
            SeedVenue(
                code = "LH-302",
                name = "Seminar & Presentation Hall 302",
                type = VenueType.LECTURE_HALL,
                building = "Science & Computing Wing",
                capacity = 60,
                equipment = "HD Projector, Video Conferencing, Glass Whiteboard"
            )
        )

        venues.forEach { venue ->
            val values = ContentValues().apply {
                put(COL_VENUE_CODE, venue.code)
                put(COL_VENUE_NAME, venue.name)
                put(COL_VENUE_TYPE, venue.type.name)
                put(COL_BUILDING, venue.building)
                put(COL_CAPACITY, venue.capacity)
                put(COL_EQUIPMENT, venue.equipment)
            }
            db.insert(TABLE_VENUES, null, values)
        }
    }

    private fun seedReservations(db: SQLiteDatabase) {
        val today = offsetDateIso(0)
        val tomorrow = offsetDateIso(1)
        val dayAfter = offsetDateIso(2)

        val entries = listOf(
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3452",
                courseTitle = "Mobile Application Development",
                lecturerName = "Dr. Kasun Silva",
                dateIso = today,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "LEC1001",
                status = ReservationStatus.CONFIRMED,
                notes = "Android Studio lab practical — bring USB debugging cables."
            ),
            SeedReservation(
                venueCode = "LH-101",
                courseCode = "ITC3104",
                courseTitle = "Software Architecture & Design Patterns",
                lecturerName = "Prof. Ruwan Jayawardena",
                dateIso = today,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "ADM001",
                status = ReservationStatus.CONFIRMED,
                notes = "Combined Semester 6 lecture. Recording enabled."
            ),
            SeedReservation(
                venueCode = "LAB-B2",
                courseCode = "OPEN-SLOT",
                courseTitle = "Open Lab Slot — IoT & Prototyping",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Tap 'Check' to inspect equipment and reserve this slot."
            ),
            SeedReservation(
                venueCode = "LH-204",
                courseCode = "IIC3421",
                courseTitle = "Cloud Computing & Microservices",
                lecturerName = "Dr. Kasun Silva",
                dateIso = today,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "STU202401",
                status = ReservationStatus.PENDING,
                notes = "Student group capstone review session."
            ),
            SeedReservation(
                venueCode = "LAB-C3",
                courseCode = "SEC3202",
                courseTitle = "Network Defense & Ethical Hacking",
                lecturerName = "Eng. Dilshan Bandara",
                dateIso = tomorrow,
                startTime = "09:00",
                endTime = "11:00",
                bookedBy = "LEC1001",
                status = ReservationStatus.CONFIRMED,
                notes = "VLAN segmentation exercise on Cisco Rack 1–3."
            ),
            SeedReservation(
                venueCode = "LH-302",
                courseCode = "OPEN-SLOT",
                courseTitle = "Open Seminar Slot — Project Presentations",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "11:30",
                endTime = "13:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Ideal for 2-minute project demos or guest talks."
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "DBA3301",
                courseTitle = "Database Systems & SQLite Internals",
                lecturerName = "Ms. Tharushi Gamage",
                dateIso = tomorrow,
                startTime = "14:00",
                endTime = "16:00",
                bookedBy = "STU202401",
                status = ReservationStatus.CONFIRMED,
                notes = "Peer study & query optimization workshop."
            ),
            SeedReservation(
                venueCode = "LH-101",
                courseCode = "AI3408",
                courseTitle = "Machine Learning Foundations",
                lecturerName = "Dr. Chamara Wijesinghe",
                dateIso = dayAfter,
                startTime = "09:00",
                endTime = "11:00",
                bookedBy = "ADM001",
                status = ReservationStatus.CONFIRMED,
                notes = "Mid-semester briefing and dataset walkthrough."
            )
        )

        val today = offsetDateIso(0)
        val tomorrow = offsetDateIso(1)
        val dayAfter = offsetDateIso(2)

        val entries = listOf(
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1013",
                courseTitle = "Mathematics I",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1033",
                courseTitle = "Physics for Technology",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1022",
                courseTitle = "Principles of Statistics",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC1042",
                courseTitle = "Software Engineering I",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC1053",
                courseTitle = "Fundamentals of Programming",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1062",
                courseTitle = "Communication Skills I / English",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1071",
                courseTitle = "Ethical Conduct of Learners*",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module (NGPA)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC1082",
                courseTitle = "Computer Organization and Architecture",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 01 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1092",
                courseTitle = "Mathematics II",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1102",
                courseTitle = "Statistical Methods",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC1113",
                courseTitle = "Object Oriented Analysis and Design",
                lecturerName = "Available for Reservation",
                dateIso = today,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC1123",
                courseTitle = "Database Systems",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1142",
                courseTitle = "Communication Skills II / English",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC1131",
                courseTitle = "Personality Development*",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module (NGPA)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC1153",
                courseTitle = "Object Oriented Programming",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 01, Semester 02 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC2162",
                courseTitle = "Mathematics for ICT",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 03 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2172",
                courseTitle = "Data Structures and Algorithms",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 03 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2183",
                courseTitle = "Networking Essentials",
                lecturerName = "Available for Reservation",
                dateIso = tomorrow,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 03 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2192",
                courseTitle = "Operating Systems",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 03 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2203",
                courseTitle = "Visual Application Programming",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 03 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2212",
                courseTitle = "Fundamentals of Multimedia",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 03 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2223",
                courseTitle = "Web Application Development",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module (duplicate code)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2223",
                courseTitle = "Web Application Development",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module (duplicate code)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2232",
                courseTitle = "Introduction to Machine Learning",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2242",
                courseTitle = "Advanced Data Structures and Algorithms",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2252",
                courseTitle = "Digital Control Systems Technology",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2262",
                courseTitle = "Network Systems Design",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC2273",
                courseTitle = "Introduction to Graphic Design",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC2282",
                courseTitle = "Economics and Financial Management",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 02, Semester 04 - Common Module"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3293",
                courseTitle = "Service Oriented Architecture and Web Services",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3303",
                courseTitle = "Human Computer Interaction",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3312",
                courseTitle = "Literature Study and Presentation",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3322",
                courseTitle = "Project Management",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3331",
                courseTitle = "Professional Ethics*",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05 (NGPA)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3341",
                courseTitle = "ICT Project",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS3353",
                courseTitle = "Advanced Database Systems",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS3362",
                courseTitle = "Software Engineering II",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3422",
                courseTitle = "Research Methods and Technical Writing",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3433",
                courseTitle = "Computer Security",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3443",
                courseTitle = "Software Quality Assurance",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3452",
                courseTitle = "Mobile Application Development",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIN3462",
                courseTitle = "System Administration",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS3472",
                courseTitle = "Software Deployment and Evolution",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS3483",
                courseTitle = "Data Mining and Warehousing",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4546",
                courseTitle = "Industrial Training",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 07"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4556",
                courseTitle = "Research Project",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 07"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC4562",
                courseTitle = "Entrepreneurship and Small Business Management",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4556",
                courseTitle = "Research Project (Continued)",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 08 (continued)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4572",
                courseTitle = "Professional Practices in ICT",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4582",
                courseTitle = "Information Systems Strategy and IT Governance",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS4593",
                courseTitle = "Microservices and Cloud Computing",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS4602",
                courseTitle = "Emerging Technologies",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Software Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3293",
                courseTitle = "Service Oriented Architecture and Web Services",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3303",
                courseTitle = "Human Computer Interaction",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3312",
                courseTitle = "Literature Study and Presentation",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3322",
                courseTitle = "Project Management",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3331",
                courseTitle = "Professional Ethics*",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05 (NGPA)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3341",
                courseTitle = "ICT Project",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIS3353",
                courseTitle = "Advanced Database Systems",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIN3372",
                courseTitle = "Advanced Networking",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIN3382",
                courseTitle = "Wireless Communication",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 05"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3422",
                courseCode = "Research Methods and Technical Writing",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3433",
                courseTitle = "Computer Security",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3443",
                courseTitle = "Software Quality Assurance",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC3452",
                courseTitle = "Mobile Application Development",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIN3462",
                courseTitle = "System Administration",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIN3492",
                courseTitle = "Advanced Mobile Technologies",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIN3502",
                courseTitle = "Distributed Networks",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Network Technology, Semester 06"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4546",
                courseTitle = "Industrial Training",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 07"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4556",
                courseTitle = "Research Project",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 07"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "ISC4562",
                courseTitle = "Entrepreneurship and Small Business Management",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4556",
                courseTitle = "Research Project (Continued)",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 08 (continued)"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4572",
                courseTitle = "Professional Practices in ICT",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "15:30",
                endTime = "17:00",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIC4582",
                courseTitle = "Information Systems Strategy and IT Governance",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "08:30",
                endTime = "10:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIM4633",
                courseTitle = "Immersive Technologies",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "10:30",
                endTime = "12:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 08"
            ),
            SeedReservation(
                venueCode = "LAB-A1",
                courseCode = "IIM4642",
                courseTitle = "Animation Technology",
                lecturerName = "Available for Reservation",
                dateIso = dayAfter,
                startTime = "13:30",
                endTime = "15:30",
                bookedBy = "SYSTEM",
                status = ReservationStatus.AVAILABLE,
                notes = "Year 03, Multimedia Technology, Semester 08"
            )
        )

        entries.forEach { entry ->
            val values = ContentValues().apply {
                put(COL_VENUE_CODE, entry.venueCode)
                put(COL_COURSE_CODE, entry.courseCode)
                put(COL_COURSE_TITLE, entry.courseTitle)
                put(COL_LECTURER_NAME, entry.lecturerName)
                put(COL_DATE_ISO, entry.dateIso)
                put(COL_START_TIME, entry.startTime)
                put(COL_END_TIME, entry.endTime)
                put(COL_BOOKED_BY, entry.bookedBy)
                put(COL_STATUS, entry.status.name)
                put(COL_NOTES, entry.notes)
            }
            db.insert(TABLE_RESERVATIONS, null, values)
        }
    }

    private data class SeedUser(
        val userId: String,
        val fullName: String,
        val email: String,
        val department: String,
        val role: UserRole,
        val rawPassword: String
    )

    private data class SeedVenue(
        val code: String,
        val name: String,
        val type: VenueType,
        val building: String,
        val capacity: Int,
        val equipment: String
    )

    private data class SeedReservation(
        val venueCode: String,
        val courseCode: String,
        val courseTitle: String,
        val lecturerName: String,
        val dateIso: String,
        val startTime: String,
        val endTime: String,
        val bookedBy: String,
        val status: ReservationStatus,
        val notes: String
    )

    companion object {
        private const val DATABASE_NAME = "campus_reservations.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_USERS = "users"
        const val TABLE_VENUES = "venues"
        const val TABLE_RESERVATIONS = "reservations"

        const val COL_USER_ID = "user_id"
        const val COL_FULL_NAME = "full_name"
        const val COL_EMAIL = "email"
        const val COL_DEPARTMENT = "department"
        const val COL_ROLE = "role"
        const val COL_PASSWORD_HASH = "password_hash"
        const val COL_CREATED_AT = "created_at"

        const val COL_VENUE_CODE = "venue_code"
        const val COL_VENUE_NAME = "venue_name"
        const val COL_VENUE_TYPE = "venue_type"
        const val COL_BUILDING = "building"
        const val COL_CAPACITY = "capacity"
        const val COL_EQUIPMENT = "equipment"

        const val COL_RES_ID = "id"
        const val COL_COURSE_CODE = "course_code"
        const val COL_COURSE_TITLE = "course_title"
        const val COL_LECTURER_NAME = "lecturer_name"
        const val COL_DATE_ISO = "date_iso"
        const val COL_START_TIME = "start_time"
        const val COL_END_TIME = "end_time"
        const val COL_BOOKED_BY = "booked_by_user_id"
        const val COL_STATUS = "status"
        const val COL_NOTES = "notes"

        fun offsetDateIso(daysFromToday: Int): String {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, daysFromToday)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calendar.time)
        }
    }
}

# 🇹🇳 Activités Tunisie

### Discover. Participate. Connect.

An Android application that connects activity organizers with participants across Tunisia.

**Activités Tunisie** is a mobile marketplace where users can discover, explore and book activities, workshops, training sessions, sports events and cultural experiences.

Developed as a collaborative university project.

---

## 📱 About the Project

The application addresses the fragmentation of activity information in Tunisia by bringing organizers and participants together on one platform.

It provides two main user experiences:

- **Participants:** Discover activities, search by location, manage favorites and book available places.
- **Organizers:** Publish activities, manage registrations and monitor reservations.

## ✨ Key Features

### 👤 Participant
- Account creation and authentication.
- Browse and search activities.
- Filter by category, location, price and format.
- GPS-based nearby activity discovery.
- Activity details and availability.
- Booking and reservation management.
- Favorites and notifications.
- User profile management.
- Offline access to locally stored data.

### 🏢 Organizer
- Dedicated organizer interface.
- Create and publish activities.
- Edit and manage published activities.
- View registered participants.
- Monitor booking capacity.
- Track on-site payments.
- Manage organization profile.

### ⚙️ Additional Features
- Local notifications and reminders.
- Countdown timers.
- Camera and gallery integration.
- Google Maps integration.
- Dark mode.
- Online/offline data management.

## 🛠️ Technologies

| Category | Technologies |
|---|---|
| Mobile Development | Java, XML, Android Studio |
| Local Database | SQLite |
| Backend | PHP |
| Remote Database | MySQL |
| API Communication | Retrofit, OkHttp |
| Background Tasks | WorkManager |
| UI Components | Material Design |

## 🏗️ Architecture

The application follows a layered architecture:

- **UI Layer:** Activities, Fragments and XML layouts.
- **Data Layer:** Models, API services and SQLite database.
- **Repository Layer:** Coordinates remote and local data sources.
- **Backend:** PHP API connected to MySQL.

The hybrid architecture allows the application to use remote data when available and local SQLite data when offline.

## 📸 Application Screenshots
| Login | Activity Catalogue |
|---|---|
| <img width="412" height="917" alt="image" src="https://github.com/user-attachments/assets/e14f5eec-69b8-41e9-8a4e-9a8efa7e7dd3" /> <img width="382" height="897" alt="image" src="https://github.com/user-attachments/assets/b9eca994-656c-4533-85d9-e63afe1452c2" />
 | <img width="477" height="1037" alt="image" src="https://github.com/user-attachments/assets/2d842b43-31cf-417f-97c1-75c5eefd5a8a" />
 |

| Activity Details | Organizer Dashboard |
|---|---|
| <img width="416" height="916" alt="image" src="https://github.com/user-attachments/assets/e3aeb475-092c-4494-b030-dd809153b052" />
 | <img width="390" height="848" alt="image" src="https://github.com/user-attachments/assets/be951ab7-1890-423f-b493-0658e7fff8de" />
 |

## 🚀 Getting Started

### Prerequisites
- Android Studio
- JDK 17
- Android SDK 35
- XAMPP or WAMP (for local backend execution)

## 👩‍💻 Project Team

**Developed by:**
- Nour El houda Zouaghi
- Oumaima Labidi

Academic Project – Mobile Development  
December 2026

# SmartMeetingScheduler

SmartMeetingScheduler is an Android application designed to streamline the process of scheduling meetings and managing groups. It intelligently handles meeting conflicts, suggests optimal time slots, and integrates directly with calendar APIs and Firebase for real-time updates.

## Features

- **User Authentication**: Secure login and user management.
- **Meeting Scheduling**: Easily schedule meetings and invite participants.
- **Smart Conflict Detection**: Automatically detects scheduling conflicts using the built-in `SchedulingEngine`.
- **Suggested Time Slots**: Recommends the best available time slots for all participants.
- **Group Management**: Create and manage groups for quick and easy meeting scheduling.
- **Calendar Integration**: Synchronizes with calendar APIs to keep your schedule up to date.
- **Real-Time Notifications**: Uses Firebase Cloud Messaging (FCM) to deliver real-time push notifications for meeting updates.
- **Cloud Database**: Leverages Firebase Firestore for real-time, scalable data synchronization.

## Tech Stack

- **Platform**: Android (Java)
- **Backend & Database**: Firebase Firestore
- **Cloud Functions**: Firebase Cloud Functions (Node.js)
- **Push Notifications**: Firebase Cloud Messaging (FCM)
- **Local Storage**: SQLite (via `DatabaseHelper`/`EventDao`)

## Getting Started

### Prerequisites
- Android Studio (latest recommended)
- A Firebase project with Firestore and FCM enabled.
- Node.js (for deploying Firebase Cloud Functions).

### Setup Instructions

1. **Clone the repository:**
   ```bash
   git clone <your-repository-url>
   ```

2. **Firebase Configuration:**
   - Add your `google-services.json` file to the `app/` directory.
   - Ensure your Firebase project is properly configured to use Firestore and Authentication.

3. **Deploy Firebase Functions (Optional but recommended for full feature set):**
   ```bash
   cd functions
   npm install
   firebase deploy --only functions
   ```

4. **Build and Run:**
   - Open the project in Android Studio.
   - Sync the project with Gradle files.
   - Build and run the app on an emulator or physical device.

## Project Structure

- `app/src/main/java/com/meetscheduler/ui/` - Contains all the Activities and UI elements (Dashboard, Login, Schedule, etc.).
- `app/src/main/java/com/meetscheduler/calendar/` - Contains the logic for calendar integration and smart scheduling algorithms.
- `app/src/main/java/com/meetscheduler/firebase/` - Firebase specific helpers (Firestore, FCM).
- `app/src/main/java/com/meetscheduler/model/` - Data models (User, Meeting, Group, CalendarEvent).
- `functions/` - Node.js Firebase Cloud functions for backend operations.


# WatchPoint – Smart Preventive & Emergency Safety Application

<p align="center">
  <b>A Smart Safety System for Inactivity Detection, Emergency Response and Proximity-Based Alerts</b>
</p>

## Overview


WatchPoint is a smart preventive and emergency safety application designed to improve personal safety through automated inactivity detection, multi-step verification, and proximity-based emergency alerts.

The application aims to identify potentially critical situations, verify user inactivity, and initiate emergency response workflows by notifying registered emergency contacts and nearby volunteers.

## Key Features

- **Inactivity Detection:** Monitors user activity to identify prolonged periods of inactivity.
- **Multi-Step Verification:** Implements verification mechanisms before triggering emergency workflows.
- **Emergency SOS:** Provides a manual SOS option for users to request immediate assistance.
- **Proximity-Based Alerts:** Uses Google Nearby Connections to facilitate alerts to nearby volunteers.
- **Emergency Contact Management:** Supports primary and secondary emergency contacts.
- **Local Data Management:** Uses SharedPreferences for storing relevant application preferences and user information.

## Technology Stack

| Category | Technologies |
|---|---|
| Programming Language | Kotlin |
| Development Environment | Android Studio |
| Mobile Platform | Android |
| Local Storage | SharedPreferences |
| Nearby Communication | Google Nearby Connections |

## Application Workflow

1. The application monitors user activity.
2. When prolonged inactivity is detected, the verification workflow begins.
3. The user is prompted to confirm their safety.
4. If verification is unsuccessful, the emergency response workflow is initiated.
5. Emergency alerts are sent through the configured notification mechanisms.
6. Nearby volunteers can be notified through proximity-based communication.

## Project Structure

```text
WatchPoint/
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           ├── res/
│           └── AndroidManifest.xml
├── gradle/
├── build.gradle
├── settings.gradle
└── README.md
```

*Note: The structure above is illustrative. Update it to match the actual repository.*

## Installation and Setup

1. Clone the repository:

```bash
git clone https://github.com/RituSolanki29/WatchPoint.git
```

2. Open the project in Android Studio.
3. Allow Gradle to synchronize dependencies.
4. Configure the required permissions and application settings.
5. Run the application on an Android device or emulator.

## Future Enhancements

- Cross-platform mobile support using React Native.
- Cloud-based emergency contact synchronization.
- Real-time location sharing.
- Improved notification delivery and alert management.
- Analytics dashboard for monitoring safety events.

## Author

**Ritu Solanki**

B.Tech – Computer Science and Engineering

GitHub: [RituSolanki29](https://github.com/RituSolanki29)

---

*WatchPoint – Making emergency response smarter through technology.*

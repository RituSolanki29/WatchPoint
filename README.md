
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


## System Architecture

The WatchPoint application follows a modular Android architecture that integrates activity monitoring, emergency verification, local data management, and proximity-based communication.

```mermaid
flowchart TD
    A["User Interaction"] --> B["Android Application (Kotlin)"]
    B --> C["Activity Monitoring"]
    C --> D["Inactivity Detection"]
    D --> E["Multi-Step Verification"]
    E --> F{"User Responds?"}
    F -->|Yes| G["Reset Monitoring"]
    F -->|No| H["Emergency Response"]
    B --> I["Manual SOS"]
    I --> H
    H --> J["Emergency Contacts"]
    H --> K["Nearby Connections"]
    K --> L["Nearby Volunteers"]
    B --> M["SharedPreferences"]
    M --> N["Local Application Data"]
```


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

## Technical Implementation

### 1. Inactivity Detection
- Monitors user activity to identify prolonged inactivity.
- Initiates the safety verification workflow when the configured inactivity threshold is reached.
- Helps identify situations where users may require assistance.

### 2. Multi-Step Verification
- Implements a verification process before initiating emergency workflows.
- Allows users to confirm their safety.
- Triggers the emergency response workflow when verification is unsuccessful.

### 3. Emergency SOS
- Provides a manual emergency trigger.
- Allows users to request assistance without waiting for inactivity detection.
- Connects the SOS functionality with the emergency response workflow.

### 4. Proximity-Based Communication
- Integrates Google Nearby Connections for proximity-based communication.
- Supports communication with nearby volunteer devices.
- Enables the application to facilitate nearby emergency alerts.

### 5. Emergency Contact Management
- Supports primary and secondary emergency contacts.
- Organizes emergency contact information for use during emergency workflows.

### 6. Local Data Persistence
- Uses Android SharedPreferences for local application data storage.
- Maintains relevant user preferences and application settings.

## Development Challenges

Some of the key engineering areas involved in this project include:

- Implementing reliable inactivity detection.
- Managing emergency verification workflows.
- Handling proximity-based device communication.
- Managing application state and locally stored information.
- Coordinating emergency workflows across different application components.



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

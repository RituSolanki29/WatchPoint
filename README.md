
# WatchPoint – Smart Preventive & Emergency Safety Application

<p align="center">
  <b>A Smart Safety System for Inactivity Detection, Emergency Response and Proximity-Based Alerts</b>
</p>

<p align="center">
  An Android-based safety application designed to support proactive
  emergency detection and response through intelligent monitoring
  and proximity-based communication.
</p>

---


## Overview

WatchPoint is a smart preventive and emergency safety application designed to enhance personal safety through inactivity detection, multi-step verification, and proximity-based emergency alerts.

The application aims to identify potentially critical situations, verify user inactivity, and initiate emergency response workflows by notifying registered emergency contacts and nearby volunteers.

## Key Features

- **Inactivity Detection:** Monitors user activity to identify prolonged periods of inactivity.
- **Multi-Step Verification:** Implements verification mechanisms before triggering emergency workflows.
- **Emergency SOS:** Provides a manual SOS option for users to request immediate assistance.
- **Proximity-Based Alerts:** Uses Google Nearby Connections to facilitate communication with nearby volunteer devices.
- **Emergency Contact Management:** Supports primary and secondary emergency contacts.
- **Local Data Management:** Uses Android SharedPreferences for storing relevant application preferences and user information.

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
2. When prolonged inactivity is detected, the safety verification workflow begins.
3. The user is prompted to confirm their safety.
4. If verification is unsuccessful, the emergency response workflow is initiated.
5. Emergency alerts are triggered through the configured mechanisms.
6. Nearby volunteer devices can be reached through proximity-based communication.

## System Architecture

The WatchPoint application integrates activity monitoring, emergency verification, local data management, and proximity-based communication.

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

    K --> L["Nearby Volunteer Devices"]

    B --> M["SharedPreferences"]
    M --> N["Local Application Data"]
```

## Installation and Setup

### Prerequisites

- Android Studio
- Android SDK
- JDK compatible with the project's Gradle configuration
- Android device or emulator

### Steps

**1. Clone the repository**

```bash
git clone https://github.com/RituSolanki29/WatchPoint.git
```

**2. Navigate to the project directory**

```bash
cd WatchPoint
```

**3. Open the project**

Open the project in Android Studio.

**4. Configure the environment**

- Allow Gradle to synchronize dependencies.
- Configure the required Android permissions.
- Ensure the required SDK and build tools are installed.

**5. Run the application**

Connect an Android device or start an emulator and run the application from Android Studio.

## Future Enhancements

- Cross-platform mobile support using React Native.
- Cloud-based emergency contact synchronization.
- Real-time location sharing.
- Improved notification delivery and emergency alert management.
- Analytics dashboard for monitoring safety events.

## Author

**Ritu Solanki**

B.Tech – Computer Science and Engineering

GitHub: [RituSolanki29](https://github.com/RituSolanki29)

**Repository:** [WatchPoint](https://github.com/RituSolanki29/WatchPoint)

---

<p align="center">
  <b>WatchPoint – Making Emergency Response Smarter Through Technology.</b>
</p>

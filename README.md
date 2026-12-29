# PlantCheck

[Open the PlantCheck prototype in Figma](https://www.figma.com/proto/6TTkQHD7NWQQJpUTamCua5/PlantCheck?node-id=12-493&t=RKZtf63pYlXJH1nc-1&scaling=min-zoom&content-scaling=fixed&page-id=1%3A3&starting-point-node-id=12%3A317) · [Android source on GitHub](https://github.com/S00274238/MobilePlantChecker)

PlantCheck is an Android app written in Kotlin with Jetpack Compose and Material 3. It stores a separate watering history for each houseplant in Room. If the basil needs water every seven days and the aloe follows a different schedule, each plant gets its own next watering date. Home separates plants waiting for their first watering from those already due.

## Run the Android app

1. Clone the repository and open the folder containing `settings.gradle.kts` in Android Studio.

   ```sh
   git clone https://github.com/S00274238/MobilePlantChecker.git
   cd MobilePlantChecker
   ```

2. Install Android SDK Platform 37 and sync Gradle. The wrapper uses Gradle 9.6.0. The daemon configuration requests JDK 25. If Gradle cannot provision it, install JDK 25 locally.
3. Select the `app` configuration and run it on an emulator or Android device with API 24 or higher. Use a phone with a camera and an ambient light sensor to try both hardware features.

From the project root on Windows, build a debug APK with `.\gradlew.bat :app:assembleDebug`. The output is `app/build/outputs/apk/debug/app-debug.apk`. On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`.

## Try a watering schedule

Open **My Plants**, choose **Add plant** and enter a name and a watering interval from 1 to 365 days. The location helps distinguish two plants with the same name. Save the plant, then open its card.

Tap **Log watering** once. Check the history and the next date. For example, a watering on 27 December with a seven-day interval gives 3 January. Change the interval to five days and the date moves to 1 January. The watering entry stays in the history.

The due date uses calendar days. A plant can become due at midnight even if the previous watering was late in the evening. The daily reminder runs separately. Enable it in **Settings** and allow notifications. WorkManager schedules a daily check for due and overdue plants. Android decides when it runs, so reminders have no fixed delivery time.

## Finding and editing plants

In **My Plants**, search by name, species or location. **Due** includes overdue plants. **Upcoming** shows plants with a future watering date. Use **All** to find a plant before its first watering.

Open a plant and choose **Edit plant** to change its location, care notes or interval. **Delete plant** asks for confirmation. Deleting a plant also removes its watering history and triggers cleanup of its photo folder.

In **Settings**, choose the system theme, light mode or dark mode. On wider screens, the navigation bar moves to the side.

## Photos and light readings

**Open camera** asks for camera access. After capture, tap the thumbnail in **Growth photos** to see the picture and its date. Photos are kept in the app’s private files under `plant-photos/<plantId>`.

In **Check light**, record spot A, move the phone, then record spot B. The live reading may keep changing. The comparison uses the two values captured when you tapped the buttons. Saving replaces the previous comparison for that plant.

**Hardware limitation.** Light Check uses `Sensor.TYPE_LIGHT`. CameraX handles photographs. A second Android Sensor Framework sensor has not been implemented.

## Tests

Run these commands from the repository root in PowerShell. The second command needs a connected Android device or a running emulator.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

| Test class | What it checks |
| --- | --- |
| [WateringDateTest](app/src/test/java/com/example/myplantchecker/WateringDateTest.kt) | Midnight, leap day and daylight saving changes |
| [PlantRepositoryTest](app/src/androidTest/java/com/example/myplantchecker/data/PlantRepositoryTest.kt) | Database migration, persistence after reopening, and per-plant photo cleanup |
| [PlantListScreenTest](app/src/androidTest/java/com/example/myplantchecker/PlantListScreenTest.kt) | Form validation, navigation, filtering, watering, editing and deletion |

## Where to find the code

The Kotlin sources are in `app/src/main/java/com/example/myplantchecker/`.

| File | Responsibility |
| --- | --- |
| [PlantCheckNavigation.kt](app/src/main/java/com/example/myplantchecker/PlantCheckNavigation.kt) | Screen routes and navigation |
| [PlantViewModel.kt](app/src/main/java/com/example/myplantchecker/PlantViewModel.kt) | Screen state and actions |
| [data/PlantDao.kt](app/src/main/java/com/example/myplantchecker/data/PlantDao.kt) and [data/PlantRepository.kt](app/src/main/java/com/example/myplantchecker/data/PlantRepository.kt) | Room queries, validation and record changes |
| [WateringDate.kt](app/src/main/java/com/example/myplantchecker/WateringDate.kt) and [WateringWorker.kt](app/src/main/java/com/example/myplantchecker/WateringWorker.kt) | Due dates and daily notification checks |
| [CameraScreen.kt](app/src/main/java/com/example/myplantchecker/CameraScreen.kt) and [GrowthGallery.kt](app/src/main/java/com/example/myplantchecker/GrowthGallery.kt) | CameraX capture and photo display |
| [LightCheckScreen.kt](app/src/main/java/com/example/myplantchecker/LightCheckScreen.kt) | Live lux readings and spot comparisons |

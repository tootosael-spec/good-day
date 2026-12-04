# Good Day Android
Native Android starter for Arabic spoken reminders. Data is stored locally. AlarmManager schedules reminders, a foreground service speaks Arabic with Android TextToSpeech, and reminders are restored after reboot. Arabic voice availability depends on installed Android TTS voices.

Android 13+ requires notification permission. Android 12+ may require allowing exact alarms in system settings. Battery optimization and device-specific restrictions may delay alarms. GitHub Actions builds a debug APK artifact; no paid service is used.

# Momo for Pixel 10

Android source prototype. No prebuilt APK or Gradle wrapper. The pure Java matching tests ran successfully. Build, permission behavior, model availability and notification layouts still require device validation.

## Pixel home screen

![Light green and dark violet study widget examples](docs/widget.svg)

*Layout illustration using the app’s avatar vectors and sample announcements. Pixel supplies the actual colors and typography.*

Long-press a blank space, choose Widgets, and drag Momo onto the home screen. Start at 4 × 3. The launcher selects one, two or three rows based on the available height. Momo uses Android 15+ Material color roles, light and dark resources, the system widget radius and a monochrome adaptive icon. Enable themed icons in Pixel Wallpaper & style to tint the launcher icon.

- Tap Ask Momo to type, the sprout bear for upcoming work, or the bear inside the panel for the next 48 hours. Ask “What quizzes do I have due tomorrow?” for local filtered results. Other questions can use Gemini Nano with matching excerpts.
- Tap All to cycle Today, Quizzes, Tomorrow and All. The arrow advances through longer lists. Tap Up next to manage sources and notes. Each widget keeps its own filter.
- Tap a task to see the original text, priority breakdown and reminder controls. Mark done hides this copy and clears its reminder. Swipe the shortcut strip to Done to restore it without a reminder. Course weights is in the same strip and in task details.
- The widget exposes derived course, task type, number and date on your home screen. Raw text stays in the app. The widget refreshes after capture or edits and requests periodic refresh every 30 minutes. Android can defer updates.

### Priority rules

Today scores 80, tomorrow 60, two days out 40, later this week (within seven days) 25, later dates 10 and unknown dates 0. A selected course adds 8, an exam 5 or quiz 3, and a clear time within three hours adds 6. Microprocessor starts selected. This score represents urgency and preference, not academic marks. Unknown dates stay for review for up to two calendar days. Imminent includes the next 48 hours, with untimed tasks today and tomorrow included. Conflicting announcements may need manual review.

Try saving notes for “Micro assignment due today” and “Software assignment due in two days”. Check their order. Switch wallpaper palettes and dark mode, resize the widget, change filters and submit a question. Verify that the launcher icon and widget follow the system palette.

## Study partner update

Momo reads visible notification text from regular WhatsApp, Microsoft Outlook and Microsoft Teams in the same Android profile. This includes personal messages from those apps. It does not sign into accounts, fetch email bodies, inspect attachments or sync the Teams assignments list. Hidden previews, grouped summaries, muted conversations and managed profile policy can leave gaps.

Enable both Connect notifications and Allow study alerts. Android settings must allow the Study reminders channel. Reopen Momo to refresh the list. No Gemini setup is needed for alerts.

- A new matching quiz, assignment, exam, viva, homework or submission announcement produces an immediate review alert. Tap it to open the source copy.
- For a recognized future date, Momo aims for 8 PM on the previous evening. If that has passed and a clear clock time is available, it tries two hours before. Otherwise it asks for review. Local device time applies. Android may delay these inexact alerts. Restarts re-arm pending reminders after unlock.
- Use Remind me on any message or saved note to choose a date and time. Reminders lists upcoming alerts and supports changing or cancelling each one. Pending reminders keep their source entries beyond 30 days until the alarm fires or is cancelled. Removing a copy cancels its alert.
- A correction might appear separately. Cancel the old reminder yourself after checking the source. Reposted or cross-posted announcements can duplicate alerts. Momo does not infer the instructor's intent or mark assignments submitted.
- Study plan asks on-device Gemini Nano for an ordered revision plan and a practice question based on the ranked excerpts. Check the referenced announcements. The plan is advisory.
- Device test with a harmless email subject "OS quiz tomorrow at 9 AM" and a Teams message "Assignment due Friday 11:59 PM". Verify the app label, review alert and time. Change one reminder to a few minutes ahead, cancel the other, then check delivery with the screen off. Repeat after a restart. Do not rely on this prototype for deadlines until tested.

## Build on Windows

Install Android Studio with platform 36, JDK 17 and Gradle 8.13. From the extracted Momo folder with Gradle on PATH and ANDROID_HOME pointing at the SDK, run:

    gradle wrapper --gradle-version 8.13
    .\gradlew.bat :app:assembleDebug

Open the Momo directory in Android Studio, sync and run on a USB debugging enabled Pixel. The debug package is app/build/outputs/apk/debug/app-debug.apk. Dependencies require internet during development. Check the merged manifest for absence of INTERNET before using private chats.

## Trial with synthetic data

1. Start with notification access off. Use Save note to enter "OS quiz tomorrow at nine, room 4". Tap Tomorrow. Check the date and original wording. AM or PM is unknown.
2. Save "Home: [your map link]" or "Brother dentist appointment 18 December at 3 PM". Search for home or appointment. Select text to copy the address. Saved notes use the time you entered them, so replace relative dates before pasting old messages.
3. Prepare Gemini Nano over Wi-Fi. After setup, try Ask Momo with airplane mode on. Check each citation. Catch up selects ranked excerpts from today and yesterday. Ask Momo searches the retained inbox. At most 20 ranked excerpts go to Nano, truncated to 650 characters each with a total budget of about 5,000 characters. A digest can omit things.
4. Android notification access is broad. Only grant it if comfortable. Momo filters for the three apps above. Have a friend send a harmless test message while the chat is closed. Reopen Momo to refresh. Repeat with a group and with a correction. Compare against WhatsApp. Test locked, muted, bundled and open chats separately.
5. Try exam mode. It keeps study keywords and possible corrections, including some unrelated changes. Disable it for family searches. Use Privacy to revoke access, then erase the test inbox.

## Limits and privacy

No WhatsApp login, message sending, chat history, background AI loop, audio transcription, live location decoding or cloud AI fallback. Android delivers notifications when available. Text can be hidden or repeated. Messages removed in WhatsApp can remain here. Removal does not prevent replay by later bundled notifications. Unpinned copies without pending reminders older than 30 days are pruned on the next capture or search. Saved notes persist until removed. SQLite is app-private without a separate database encryption key. Backup is disabled in the manifest. Use a locked device. Android system services manage AI provisioning.

Dates use device local time, first recognized date only, day/month order. Kal is provisionally interpreted as tomorrow. Ambiguous dates, changes in separate messages, names and chat references need human verification. This is a reading aid. Check original announcements before relying on deadlines.

## Re-run the matcher tests

    javac --release 17 -d classes app/src/main/java/local/momo/Index.java app/src/main/java/local/momo/Study.java app/src/main/java/local/momo/Agenda.java Check.java
    java -cp classes local.momo.Check




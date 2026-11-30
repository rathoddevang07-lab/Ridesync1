# RideSync — Bike Ride Group Intercom & Synced Music App (Android)

**RideSync** ek Android application hai jo bike riders ke group ke liye banayi gayi hai:
- **Admin-Controlled Ride Room**: Ek ride leader (Admin) 6-digit room code banata hai aur baaki riders usse connect hote hain.
- **Group Voice Intercom (WebRTC)**: Bina normal phone call kiye sabhi connected riders aapas mein live baat kar sakte hain (Open Mic ya Push-to-Talk, Bluetooth helmet headset support ke saath).
- **Synchronized Music Sharing (Media3 / ExoPlayer)**: Admin jo song play karta hai, sabhi riders ke phone par ek saath sync mein bajta hai.
- **Smart Audio Ducking**: Jab koi rider bolta hai, music ki volume automatically kam ho jaati hai aur bolna band hone par wapas normal ho jaati hai.
- **Background Foreground Service**: Phone ki screen lock hone par bhi intercom aur music chalu rehta hai.

---

## Android Studio Mein Kaise Setup Karein

1. **Project Open Karein**:
   - Android Studio (Ladybug / Jellyfish ya naya version) open karein.
   - `File > Open` par click karke is `RideSyncApp` folder ko select karein.

2. **Firebase Setup (Room Sync & Signaling ke liye zaroori)**:
   - [Firebase Console](https://console.firebase.google.com/) par ek naya project banayein.
   - Android app add karein with Package Name: `com.ridesync.app`.
   - `google-services.json` download karke `app/google-services.json` mein rakhein.
   - Firebase Console mein **Realtime Database** enable karein (Test Mode ya authenticated rules ke saath).

3. **Build & Run**:
   - Gradle sync complete hone dein.
   - Apne Android phone par **USB Debugging** on karke connect karein (ya `Build > Build Bundle(s) / APK(s) > Build APK(s)` se APK banayein aur sabhi riders ke phones mein install karein).

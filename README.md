# TrueMatch

TrueMatch is a mobile application designed to connect people based on real-world behavioural data rather than static profiles.  
By leveraging smartphone sensor data and activity patterns, TrueMatch computes dynamic compatibility scores between users, providing a more meaningful and authentic matching experience.

---

## Project Overview

TrueMatch integrates multiple components across Android, Firebase, and backend services to form a distributed architecture:

. Android App (app/) — The main client application built with Kotlin and Jetpack Compose. It handles user registration, authentication, and data collection through smartphone sensors.  
. Firebase — Used for Authentication and Firestore Datastore. Manages user accounts, stores structured and derived data, and synchronizes updates in real time.  
. Backend Server (truematch_server/) — Responsible for processing data, computing matching scores, and updating user metrics stored in Firestore.

---

## Setup, Configuration and Installation

1. Clone the repository into your AndroidStudioProjects folder
   ```
   git clone https://github.com/cleresk/uommcsp.git
   cd uommcsp
   ```
2. Open the project in Android Studio
3. Build and run
  ```
  ./gradlew assembleDebug
  ```
4. Run backend:
  The instructions that explain on how to run the backend can be found under _truematch_server/README.md_

---

## Contributors

Group 2 · Authors:
1659029 · Zijun Xing · zijunxing@student.unimelb.edu.au
1252032 · Shasha Wu · shashaw1@student.unimelb.edu.au
1266285 · Zherui Wang · zheruiw@student.unimelb.edu.au
1695793 · Yash Arjun Aslekar · yaslekar@student.unimelb.edu.au
1641428 · Nathan Charles Lopes · lopesn@student.unimelb.edu.au
1780512 · Karl Jorge Cleres Andreo · kcleresandre@student.unimelb.edu.au

---

## Video Walkthrough

The link for the video will be icluded in the report.

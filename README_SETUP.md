# Setup (Android Studio, Java)

1. New Project > "Empty Views Activity", Language: Java, package com.example.clinicregister
   (if you use another package, change the `package` line in the 3 .java files).
2. Copy Patient.java, PatientAdapter.java, MainActivity.java into app/src/main/java/<package>/
3. Copy res/layout/*.xml and res/values/arrays.xml into app/src/main/res/ (replace activity_main.xml).
4. Add <uses-permission android:name="android.permission.INTERNET"/> to AndroidManifest.xml.
5. Firebase: Tools > Firebase > Cloud Firestore (Assistant adds google-services.json + dependencies),
   or manually: put google-services.json in app/, add the google-services plugin and:
     implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
     implementation("com.google.firebase:firebase-firestore")
     implementation("androidx.recyclerview:recyclerview:1.3.2")
6. Sync, run. Rules: paste firebase/firestore.rules in Firestore > Rules > Publish.
7. Before zipping: Build > Clean Project.

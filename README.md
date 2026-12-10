# BENJVMIN243 SEM2 Reader

Dedicated Android reader for Semester 2 Botany and Biochemistry.

## Included in this repository
- Android Studio / Gradle project and WebView reader
- Timed 20-second-per-question starter quiz, grounded in the uploaded Botany and Biochemistry materials
- GitHub Actions pipeline for document text extraction (including OCR for scanned PDFs) and debug APK packaging

## Course files still need to be added to GitHub
The two original ZIPs were received and extracted in the preparation workspace, but the original documents and full extracted text have **not yet been committed into this repository**.

To populate the app:
1. Download the prepared source-materials ZIP from the ChatGPT conversation.
2. Extract it on your computer.
3. Upload the files inside its `source_materials/` folder into this repository's `source_materials/` directory. You may instead upload the extracted `extracted_course_text.md` file into `source_materials/` for a text-only import.
4. Commit and push. The Actions workflow automatically extracts the files and builds the APK.

The source archive contains 22 original documents (9 Botany and 13 Biochemistry) plus the extracted text and a manifest. Scanned PDFs are OCR-processed by the workflow; OCR can contain errors, so original PDFs remain important for diagrams and exact formatting.

## Download the APK
Open **Actions → SEM2 Reader — Extract Text and Build APK**, select the latest successful run, and download the `BENJVMIN243-SEM2-Reader-APK` artifact. The APK is a debug build suitable for installing on Android.

## Build details
- Java 17
- Gradle 8.9
- Android Gradle Plugin 8.7.3
- Minimum Android SDK 23

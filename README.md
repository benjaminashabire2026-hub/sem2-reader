# BENJVMIN243 SEM2 Reader

Android learning reader for Semester 2 Botany and Biochemistry.

## Features in the app
- Course Reader with subject filter and keyword search.
- Video Lessons with embedded YouTube players and Botany/Biochemistry filters. Internet is required for streaming.
- Timed multiple-choice quizzes with a 20-second timer, scoring, explanations, restart, and subject/chapter filters.
- Ben Study Companion: searches the packaged lecture text and returns matching passages with source headings. This is a source-grounded search helper, not a cloud generative-AI chatbot.
- GitHub Actions workflow that extracts PDF, PowerPoint and Word text (OCR for scanned PDFs) and builds an Android debug APK.

## Important: add the lecture library
The original source documents were extracted in the preparation workspace, but the 22 original files and full extracted text have **not yet been committed into this repository**. The current APK therefore contains the app features and starter quiz, but the complete lecture reader and Ben's full-text search remain empty until course text is added.

To populate the app:
1. Download the prepared source-materials ZIP from the ChatGPT conversation.
2. Extract it on your computer.
3. Upload the files inside its `source_materials/` folder into this repository's `source_materials/` directory. For a text-only import, upload `extracted_course_text.md` into `source_materials/`.
4. Commit and push. GitHub Actions extracts the text and builds a new APK automatically.

The archive contains 22 original documents (9 Botany and 13 Biochemistry), extracted text and a manifest. Scanned-page OCR can contain errors; keep the original documents for diagrams and exact formatting.

## Build and download
Open **Actions → SEM2 Reader — Extract Text and Build APK**, select the latest successful run, and download the `BENJVMIN243-SEM2-Reader-APK` artifact. The APK is a debug build for Android installation.

## Build details
- Java 17
- Gradle 8.9
- Android Gradle Plugin 8.7.3
- Minimum Android SDK 23

# BENJVMIN243 SEM2 Reader

Dedicated Android learning reader for Semester 2 Botany and Biochemistry.

## Current repository state
- Native Android WebView shell and Gradle project are committed.
- GitHub Actions workflow extracts readable text from PDF, PowerPoint and Word files, then builds a debug APK.
- **The original course archives have not yet been transferred into this repository**, so extracted text is not yet populated with your lecture content.

## Add the course materials
Place supplied Botany and Biochemistry source files under `source_materials/`. Supported formats: PDF, PPTX, DOCX, TXT and Markdown. Then push the files. GitHub Actions will extract text into `app/src/main/assets/www/data/extracted_course_text.md`, build the Android APK and publish it as an artifact.

Scanned PDFs may contain no selectable text; preserve their original visual content separately for viewing in the reader.

## Build
Open **Actions → SEM2 Reader — Extract Text and Build APK → Run workflow**. Download `BENJVMIN243-SEM2-Reader-APK` after a successful run.

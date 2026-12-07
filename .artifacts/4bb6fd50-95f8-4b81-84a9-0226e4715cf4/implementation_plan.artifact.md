# Implementation Plan - WhatsApp Status Saver Enhancements

Enhance the existing WhatsApp Status Saver application with Save to Gallery, dedicated WhatsApp Share, and intelligent SAF folder guidance pointing directly to the WhatsApp `.Statuses` folder.

## User Review Required

> [!IMPORTANT]
> - **MediaStore API**: Uses MediaStore to save photos to `Pictures/WhatsApp Status Saver/` and videos to `Movies/WhatsApp Status Saver/` without requiring legacy storage permissions or `MANAGE_EXTERNAL_STORAGE`.
> - **Direct SAF Guidance**: Uses `DocumentsContract.EXTRA_INITIAL_URI` to prompt the system file picker to open directly at `Android/media/com.whatsapp/WhatsApp/Media/.Statuses/` where supported.

## Proposed Changes

### Core Data & Repository Layer
- [MODIFY] [StatusRepository.kt](file:///C:/Users/Admin/AndroidStudioProjects/WhatsAppStatusSaver/app/src/main/java/com/statussaver/whatsapp/data/repository/StatusRepository.kt)
  - Implement `saveMediaToGallery(context, media)` using MediaStore (`Pictures/WhatsApp Status Saver` for images, `Movies/WhatsApp Status Saver` for videos).
  - Enhance `shareMedia` with WhatsApp-specific intent targeting (`com.whatsapp`), proper MIME types, `ClipData`, and Sharesheet fallback.

### UI & Presentation Layer
- [MODIFY] [MainViewModel.kt](file:///C:/Users/Admin/AndroidStudioProjects/WhatsAppStatusSaver/app/src/main/java/com/statussaver/whatsapp/ui/main/MainViewModel.kt)
  - Add `saveMedia(media, onResult)` action communicating with `StatusRepository`.
- [MODIFY] [MediaPreviewScreen.kt](file:///C:/Users/Admin/AndroidStudioProjects/WhatsAppStatusSaver/app/src/main/java/com/statussaver/whatsapp/ui/preview/MediaPreviewScreen.kt)
  - Add prominent **Save** and **Share** buttons in the preview top bar / bottom bar with Toast/Snackbar feedback.
- [MODIFY] [HomeScreen.kt](file:///C:/Users/Admin/AndroidStudioProjects/WhatsAppStatusSaver/app/src/main/java/com/statussaver/whatsapp/ui/main/HomeScreen.kt)
  - Implement intelligent initial URI intent configuration (`DocumentsContract.EXTRA_INITIAL_URI`) for `ACTION_OPEN_DOCUMENT_TREE` pointing directly to `Android/media/com.whatsapp/WhatsApp/Media/.Statuses/`.

## Verification Plan

### Automated Tests
- Build project successfully using Gradle (`./gradlew assembleDebug`).
- Verify zero compilation errors.

### Manual Verification
- Deploy to connected physical device (`eb62619f`).
- Test folder connection button (verify SAF opens towards WhatsApp media statuses directory where accessible).
- Test viewing photo/video statuses.
- Test saving photo and video to gallery (verify appearance in Gallery app under "WhatsApp Status Saver").
- Test resharing to WhatsApp.

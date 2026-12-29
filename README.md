# PDF Nova

**PDF Nova** is a modern, offline-first Android PDF Reader, Annotation Studio, PDF Toolkit, and Multilingual AI Document Assistant built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **Android PdfRenderer**, **PDFBox-Android**, and **Firebase AI Logic (Gemini)**.

## Implemented Features

### 1. Home Dashboard
- Glassmorphic hero banner inspired by Samsung One UI with instant **Import PDF** action.
- Live instant search across documents and authors.
- **Continue Reading** spotlight card with progress indicator and direct AI assistant shortcut.
- Workspace Insights tiles (documents, storage used, pages read, reading time).
- Quick category pills, Favorites horizontal shelf, and Recently Opened / Imported lists.

### 2. Advanced PDF Reader
- Smooth **Vertical Continuous** and **Horizontal / Single-Page** reading modes.
- **Pinch-to-zoom** (up to 4.5×) and **Double-tap zoom** (1× ↔ 2.25×) with panning.
- **Night reading mode** optical inversion filter and independent in-reader **brightness** dimming.
- Full-screen immersive tap-to-toggle chrome, page thumbnail strip, and **Go to Page** dialog.
- **Password-protected PDF** detection and decryption dialog.
- Embedded **Table of Contents (TOC)** viewer, **Bookmarks**, **In-PDF full-text search** with snippets, and **PDF Metadata Inspector**.
- Memory-efficient rendering with `PdfRenderer` + LRU bitmap cache so large documents stay smooth.
- Automatic reading progress restoration and session duration tracking.

### 3. Document Management
- Zero broad storage permissions: imports PDFs via Android **Storage Access Framework (SAF)**.
- Handles incoming `ACTION_VIEW` intents for `application/pdf`.
- Custom **Folders** with color accents, **Sort** by Date/Name/Size, **Favorites**, **Rename**, **Move**, **Multi-select bulk operations**, **Share** via `FileProvider`, and **Delete** with confirmation.
- Automatic first-page JPEG thumbnails generated on import.

### 4. Editing, Annotation & PDF Studio
- **Annotations** saved in Room with **Undo / Redo**: Highlight, Underline, Strikethrough, Freehand Draw, Text Labels, and Sticky Notes in 5 accent colors.
- **Signatures**: draw a signature with a finger on the pad, save it for reuse, place it on any page, drag it into position, pull the corner to resize, then export or share the signed PDF.
- **Export Annotated PDF**: Burns annotations and signatures directly into a new PDF via Android `Canvas` overlays (preserving Unicode/Arabic text).
- **On-Device PDF Studio Tools**:
  - Merge multiple PDFs
  - Split / Extract pages by custom range (e.g. `1-3, 5`)
  - Rotate all or selected pages (`+90°`, `180°`, `-90°`)
  - Reorder pages interactively
  - Inspect full PDF metadata

### 5. Multilingual AI PDF Assistant (Gemini)
- Powered by **Firebase AI Logic** (`gemini-4-hydrogen` with automatic split-timeout failover to `gemini-3.5-flash-lite`) — no client-side API key needed.
- Streaming responses for **Summarize**, **Explain**, **Key Points**, **Chapter Summaries**, **Study Notes**, and multi-turn **Q&A**.
- Supports **English**, **Arabic (العربية)**, and **French (Français)** response languages with persistent history per document.
- Clear online/offline distinction: local reading works 100% offline; AI requires internet connectivity.

### 6. Appearance, Localization & Backup
- **Dark**, **Light**, and **System** Material 3 themes with bundled **Space Grotesk**, **Plus Jakarta Sans**, and **Cairo** fonts.
- Instant in-app switching between **English (LTR)**, **العربية (RTL)**, and **Français (LTR)**.
- JSON metadata **Backup & Restore** via SAF and thumbnail cache cleanup.

## Project Structure
```
app/src/main/java/com/example/
├── MainActivity.kt               # App Check init, edge-to-edge, RTL wrapper, NavHost
├── MainViewModel.kt              # Library, folders, preferences, backup/restore state
├── PdfNovaApp.kt                 # PDFBox resource initialization & AppContainer
├── core/
│   ├── AppContainer.kt           # Manual dependency injection container
│   ├── ai/AiAssistantRepository.kt
│   ├── appcheck/AppCheckConfig.kt
│   ├── data/DocumentRepository.kt
│   ├── database/                 # Room entities, DAOs, PdfNovaDatabase
│   ├── datastore/                # ReadingPreferencesStore
│   ├── i18n/AppStrings.kt        # EN / AR (RTL) / FR localization
│   ├── pdf/                      # PdfEngine, PdfModels, SampleGuideGenerator
│   ├── signature/SignatureStore.kt  # Signature PNG storage, trimming, stroke rendering
│   └── ui/                       # Glassmorphic design system & shared dialogs
├── feature/
│   ├── ai/AiAssistantSheet.kt
│   ├── home/HomeScreen.kt
│   ├── library/LibraryScreen.kt
│   ├── reader/                   # PdfReaderScreen, ReaderViewModel
│   ├── settings/SettingsScreen.kt
│   ├── signature/SignatureUi.kt  # Signature pad dialog & saved-signature picker
│   └── tools/                    # ToolsScreen, ToolsViewModel
└── ui/theme/                     # Color, Type, Theme tokens
```

## Build & Test
```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```

CI builds and artifact uploads are automated in `.github/workflows/android-ci.yml`.

## Known Limitations
- Scanned image-only PDFs do not yet include on-device OCR for search or AI extraction.
- Native free-text character selection highlights rely on the drag-rectangle Highlight/Underline/Strikethrough tools rather than OS text-span handles because `PdfRenderer` renders raster bitmaps.
- Online AI features require active internet access and valid Firebase AI Logic / App Check configuration.

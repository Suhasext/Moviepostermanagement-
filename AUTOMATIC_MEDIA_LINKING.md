# Automatic Media File Detection & Linking System

## 🎯 Overview
This system automatically detects media files in your Downloads folder and links them to matching content in your watchlist without any manual input.

## ✨ Features

### 1. **Automatic File Parsing**
- Extracts title, year, season, episode from filenames
- Supports common naming formats:
  - Movies: `Good Will Hunting (1997) [1080p].mp4`
  - TV Shows: `Breaking Bad S01E01 1080p.mkv`
  - Variants: `1x01`, `Season 1 Episode 1`, etc.

### 2. **Intelligent Matching**
- Uses title similarity (fuzzy matching)
- Year validation for movies
- Season/episode validation for TV shows
- Confidence scoring to ensure accurate matches

### 3. **New TV Show UI**
- **Season selector** on the left
- **Episode list** on the right with play buttons
- Visual indicators for:
  - Watched episodes (green checkmark)
  - Unwatched episodes (episode number)
  - Missing files (grayed out)
  
### 4. **Background Scanning**
- Automatic periodic scanning
- One-time manual scan option
- Scan results notification

## 📂 New Files Created

### Core Logic
1. **ParsedMediaFile.kt** - Data model for parsed file information
2. **MediaFileParser.kt** - Extracts metadata from filenames
3. **MediaMatcher.kt** - Matches files to content items
4. **MediaScanWorker.kt** - Background scanning worker

### UI Components
5. **EpisodeSelectionDialog.kt** - Premium episode selector UI

## 🔧 How It Works

### For Movies:
1. Download `Good Will Hunting (1997) [1080p].mp4`
2. System extracts: Title="Good Will Hunting", Year=1997
3. Finds matching poster in database
4. Updates `filePath` automatically
5. Play button appears on detail screen

### For TV Shows:
1. Download `Breaking Bad S01E01 [1080p].mkv`
2. System extracts: Title="Breaking Bad", Season=1, Episode=1
3. Finds matching show in database
4. Updates `episodeFiles` map: "S01E01" → file path
5. Episode appears in new selector dialog

## 🚀 Usage

### Manual Scan (Settings)
```kotlin
// Trigger scan from settings
WorkManager.getInstance(context)
    .enqueueUniqueWork(
        MediaScanWorker.WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        OneTimeWorkRequestBuilder<MediaScanWorker>()
            .setInputData(
                workDataOf(
                    MediaScanWorker.KEY_SCAN_PATH to downloadsPath
                )
            )
            .build()
    )
```

### Automatic Periodic Scan
```kotlin
// Set up periodic scanning (every 6 hours)
WorkManager.getInstance(context)
    .enqueueUniquePeriodicWork(
        "periodic_media_scan",
        ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<MediaScanWorker>(6, TimeUnit.HOURS)
            .build()
    )
```

## 📱 Updated UI Flow

### TV Show Playback:
**Before:** Click Play → Single file plays  
**After:** Click Play → Episode dialog → Select season → Select episode → Play

### Episode Dialog Layout:
```
┌────────────────────────────────────────┐
│  Show Title          │ 🗙 Close        │
│  3 Seasons           │                 │
├────────────┬──────────────────────────┤
│ Seasons    │ Episodes                  │
│            │                           │
│ ┌─Season 1 │ 1. Pilot           ▶     │
│ │ 8/10     │ 2. Cat's in the... ✓     │
│ │          │ 3. ...             ▶     │
│ └          │                           │
│            │                           │
│   Season 2 │                           │
│   0/12     │                           │
└────────────┴──────────────────────────┘
```

## 🎨 Supported Filename Formats

### Movies:
- `Movie Title (YEAR) [Quality].ext`
- `Movie.Title.YEAR.Quality.ext`
- `Movie_Title_YEAR_Quality.ext`

### TV Shows:
- `Show Name S01E01 [Quality].ext`
- `Show.Name.1x01.Quality.ext`
- `Show Name - Season 1 Episode 1.ext`
- `Show_Name_S01_E01.ext`

### Quality Tags (auto-detected):
- 480p, 720p, 1080p, 2160p, 4K
- BluRay, WEB-DL, WEBRip, HDRip

## ⚙️ Configuration

### Minimum Match Confidence
Default: 0.6 (60%)
- Higher = More accurate, fewer matches
- Lower = More matches, possible false positives

### Scan Folder
Default: `/storage/emulated/0/Download`
Can be customized in settings

## 🔮 Future Enhancements

1. **Real-time folder monitoring** (FileObserver)
2. **Bulk operations** (rescan all, clear links)
3. **Match history** (view/undo automatic links)
4. **Custom naming patterns** (user-defined regex)
5. **Network drive support** (SMB, NFS)

## 🐛 Troubleshooting

### No Files Detected
- Check storage permissions
- Verify correct download folder path
- Ensure files have video extensions

### Wrong Matches
- Increase minimum confidence threshold
- Add year to poster in database
- Manually edit file link in Add/Edit screen

### Files Not Playing
- Check file path still exists
- Verify video player installed
- Grant storage read permissions

## 📊 Statistics

After each scan, you'll receive:
- Files scanned count
- Files matched count  
- Files linked count

---
**Ready! Download your content and let the app handle the rest! 🎬**

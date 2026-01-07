# 🚀 Quick Start: Automatic Media Linking

## Setup Complete! ✅

Your app now has **automatic media file detection and linking**. Here's how to use it:

## 📥 How to Use

### Step 1: Add Content to Watchlist
1. Open the app
2. Add a movie or TV show to your watchlist (e.g., "Good Will Hunting", "Breaking Bad")
3. The poster gets added with title and year information

### Step 2: Download Media Files
Download your media files with these naming formats:

**Movies:**
```
Good Will Hunting (1997) [1080p].mp4
The Shawshank Redemption (1994).mkv
Inception.2010.1080p.BluRay.mp4
```

**TV Shows:**
```
Breaking Bad S01E01 Pilot.mkv
Game of Thrones 1x01 [1080p].mp4
The Office - S02E05 - Halloween.mkv
```

### Step 3: Automatic Linking
#### Option A: Manual Scan (Recommended First Time)
1. Go to **Settings** (gear icon)
2. Scroll to **"Media Library"** section
3. Tap **"Scan for Media Files"**
4. Wait for the scan to complete
5. You'll see: "✓ Linked X of Y files"

#### Option B: Automatic (Coming Soon)
The app will auto-scan every 6 hours in the background.

### Step 4: Play Your Content

#### For Movies:
1. Open the movie's detail page
2. Click the **Play** button
3. Choose your video player
4. Movie plays from Downloads folder!

#### For TV Shows:
1. Open the show's detail page
2. Click the **Play** button
3. **NEW:** Episode selection dialog appears!
   - Select season on the left
   - See all episodes on the right
   - Click play next to any episode
4. Episode plays!

## 🎨 Episode Dialog Features

- **Season List** (Left): Shows watch progress (e.g., "8/10 watched")
- **Episode List** (Right): 
  - ✓ Green checkmark = Watched
  - Number badge = Unwatched
  - Gray = File not linked
  - ▶ Play button = Ready to watch

## 📝 File Naming Tips

### Best Practices:
1. **Include year for movies**: `Movie Title (YEAR).ext`
2. **Use S##E## format for TV shows**: `Show Name S01E01.ext`
3. **Keep original names when possible**
4. **Quality tags are optional**: [1080p], [4K], etc.

### The Parser Understands:
- Multiple quality formats (480p, 720p, 1080p, 4K, etc.)
- Different separators (dots, spaces, underscores)
- Brackets and parentheses
- Release groups (YIFY, RARBG, etc.)

## ⚙️ Advanced Settings

### Matching Confidence
- Default: 60% (balanced)
- Lower = More matches (may have some incorrect)
- Higher = Fewer matches (only very confident matches)

### Custom Scan Path
Currently scans: `/storage/emulated/0/Download`
- You can modify this later in settings

## 🔍 Troubleshooting

### "No files linked"
- Check file names include title and year/season
- Ensure content exists in watchlist
- Try adding year to poster if missing
- Verify files are in Downloads folder

### "Wrong file linked"
- Manually update in Add/Edit Content screen
- Increase confidence threshold
- Ensure year matches in filename and poster

### "Episode not showing"
- Verify S##E## format in filename
- Check show has correct season/episode count
- Manually link in Add Content screen

## 📊 What Gets Automatically Linked?

✅ Movies if:
- Title matches (fuzzy matching)
- Year matches or is within 1 year
- File is in Downloads folder

✅ TV Show Episodes if:
- Show title matches
- Season number is valid
- Episode number is valid
- File is in Downloads folder

## 🎯 Example Workflow

```
1. Add "Breaking Bad" to watchlist
   → App knows it has 5 seasons

2. Download "Breaking Bad S01E01 Pilot [1080p].mkv"
   → Save to Downloads folder

3. Tap "Scan for Media Files" in Settings
   → App finds file, recognizes:
      - Title: "Breaking Bad"
      - Season: 1
      - Episode: 1
   → Automatically links to your Breaking Bad poster

4. Open Breaking Bad detail page
   → Click Play button
   → Episode dialog appears
   → Season 1 shows "1/13 watched"
   → Episode 1 has play button ▶
   → Click play → Enjoy!
```

## 🚀 Next Steps

1. **Test with one movie** first
2. **Test with one TV episode**
3. **Scan your entire Downloads folder**
4. **Enjoy your organized library!**

---

**Need help?** Check `AUTOMATIC_MEDIA_LINKING.md` for detailed technical information.

**Enjoy your fully automated media library! 🎬📺**

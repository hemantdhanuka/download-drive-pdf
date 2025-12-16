# PDF Downloader from Google Drive

Simple Java utility to download PNG images from Google Drive viewer and combine them into high-quality PDFs.

## Features

- ✅ **Simple**: Just paste curl command and run
- ✅ **Automatic**: Downloads all pages starting from page 0 until error occurs
- ✅ **Quality**: Lossless PDF encoding (no quality loss)
- ✅ **Organized**: PDFs saved in `pdfs/` folder
- ✅ **Interactive**: Prompts for output filename

## How to Use

### Step 1: Get Your Curl Command

1. Open Google Drive document in browser
2. Open Developer Tools (F12 or Right-click → Inspect)
3. Go to **Network** tab
4. Refresh page or navigate to any page
5. Find request to `viewerng/img` (it will have `page=` in the URL)
6. Right-click on that request → **Copy** → **Copy as cURL**

### Step 2: Paste Curl to File

Create `curl.txt` in the project folder and paste your curl command there:

```bash
nano curl.txt
# Paste your curl command, save and exit
```

**Note:** The page number in your curl doesn't matter - the app always starts from page 0.

### Step 3: Run

```bash
mvn exec:java -Dexec.mainClass="com.pdfdownloader.Main"
```

When prompted, enter your desired PDF filename (without `.pdf` extension).

### Step 4: Get Your PDF

PDF is saved in the `pdfs/` folder with your specified filename.

**Example:**
- Enter filename: `my_document`
- PDF saved as: `pdfs/my_document.pdf`

## Build Standalone JAR (Optional)

```bash
mvn clean package
java -jar target/pdf-downloader-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## How It Works

1. Reads curl command from `curl.txt`
2. Always starts downloading from **page 0** (ignores page number in curl)
3. Downloads pages sequentially: 0, 1, 2, 3... until error occurs
4. Combines all PNG images into a single PDF
5. Saves PDF to `pdfs/` folder with your specified filename
6. Cleans up temporary files automatically

## Requirements

- **Java 11+** (includes built-in HTTP client)
- **Maven 3.6+** (for building)

Check if installed:
```bash
java -version
mvn -version
```

## Project Structure

```
download-pdf-project/
├── curl.txt              # Paste your curl command here
├── pdfs/                 # Generated PDFs (created automatically)
├── temp_pages/           # Temporary PNG files (auto-cleaned)
├── pom.xml               # Maven configuration
└── src/main/java/com/pdfdownloader/
    ├── Main.java         # Main application
    └── PdfCreator.java   # PDF creation logic
```

## Troubleshooting

### "curl.txt is empty or invalid"
- Make sure `curl.txt` contains a valid curl command
- Check that it includes `curl` and `--location` in the command

### "Page X is not a valid PNG"
- Usually means cookies/authentication expired
- Get a fresh curl command from browser
- Check that you're logged into Google Drive

### "No pages downloaded!"
- Verify your curl command works (try it manually first)
- Check that cookies are still valid
- Ensure the document is accessible

## Notes

- **Page numbering**: Always starts from page 0, regardless of page number in curl
- **Quality**: Uses lossless encoding - no quality loss
- **Order**: Pages are automatically sorted by page number in PDF
- **Cleanup**: Temporary files are automatically deleted after PDF creation

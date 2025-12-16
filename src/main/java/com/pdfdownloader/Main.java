package com.pdfdownloader;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {
    
    private static final String CURL_FILE = "curl.txt";
    private static final String TEMP_DIR = "temp_pages";
    private static final String PDF_DIR = "pdfs";
    
    public static void main(String[] args) {
        System.out.println("PDF Downloader");
        System.out.println("Reading curl from: " + CURL_FILE);
        
        Scanner scanner = new Scanner(System.in);
        
        try {
            // Read curl from file
            String curlCommand = new String(Files.readAllBytes(Paths.get(CURL_FILE))).trim();
            
            // Remove comment lines and check if curl command exists
            String[] lines = curlCommand.split("\n");
            StringBuilder actualCurl = new StringBuilder();
            for (String line : lines) {
                String trimmed = line.trim();
                if (!trimmed.isEmpty() && !trimmed.startsWith("#")) {
                    actualCurl.append(line).append("\n");
                }
            }
            curlCommand = actualCurl.toString().trim();
            
            if (curlCommand.isEmpty() || !curlCommand.contains("curl") || !curlCommand.contains("--location")) {
                throw new IllegalArgumentException("Error: curl.txt is empty or invalid. Please paste your curl command there.");
            }
            
            // Create pdfs directory
            Files.createDirectories(Paths.get(PDF_DIR));
            
            // Ask for output filename
            System.out.print("\nEnter output PDF filename (without .pdf extension): ");
            String filename = scanner.nextLine().trim();
            if (filename.isEmpty()) {
                filename = "output";
            }
            String outputFile = PDF_DIR + "/" + (filename.endsWith(".pdf") ? filename : filename + ".pdf");
            
            // Create temp directory for PNGs
            Files.createDirectories(Paths.get(TEMP_DIR));
            
            // Download all pages
            List<String> pngFiles = downloadAllPages(curlCommand);
            
            if (pngFiles.isEmpty()) {
                System.err.println("No pages downloaded!");
                return;
            }
            
            // Create PDF from PNGs
            PdfCreator.createPdf(pngFiles, outputFile);
            
            // Clean up temp files
            for (String pngFile : pngFiles) {
                Files.deleteIfExists(Paths.get(pngFile));
            }
            Files.deleteIfExists(Paths.get(TEMP_DIR));
            
            System.out.println("\n✅ Done! PDF saved to: " + outputFile);
            
        } catch (IOException e) {
            System.err.println("Error reading curl.txt: " + e.getMessage());
            System.err.println("Please create curl.txt file and paste your curl command there.");
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            scanner.close();
        }
    }
    
    private static List<String> downloadAllPages(String curlCommand) throws IOException, InterruptedException {
        // Always start from page 0, regardless of what's in curl command
        System.out.println("Starting download from page 0...");
        
        List<String> pngFiles = new ArrayList<>();
        int pageNum = 0;
        
        while (true) {
            // Replace page number in curl command
            String modifiedCurl = replacePageNumber(curlCommand, pageNum);
            
            // Execute curl and save to temp file (use zero-padded filename for correct sorting)
            String pngFile = TEMP_DIR + "/page_" + String.format("%04d", pageNum) + ".png";
            
            if (!executeCurl(modifiedCurl, pngFile)) {
                System.out.println("Page " + pageNum + " not found. Stopping.");
                break;
            }
            
            // Validate PNG file (check file exists and has content first)
            File file = new File(pngFile);
            if (!file.exists() || file.length() == 0) {
                System.out.println("Page " + pageNum + " not downloaded. Stopping.");
                Files.deleteIfExists(Paths.get(pngFile));
                break;
            }
            
            // Check if file is too small (might be error page)
            if (file.length() < 100) {
                System.out.println("Page " + pageNum + " file too small (might be error page). Stopping.");
                Files.deleteIfExists(Paths.get(pngFile));
                break;
            }
            
            // Check if it's a valid PNG
            if (!isValidPng(pngFile)) {
                System.out.println("Page " + pageNum + " is not a valid PNG (might be HTML error page). Stopping.");
                // Debug: check if it's HTML
                try {
                    byte[] content = Files.readAllBytes(Paths.get(pngFile));
                    if (content.length > 0 && content[0] == '<') {
                        System.out.println("  (Received HTML instead of PNG - check cookies/authentication)");
                    }
                } catch (Exception e) {
                    // Ignore
                }
                Files.deleteIfExists(Paths.get(pngFile));
                break;
            }
            
            pngFiles.add(pngFile);
            System.out.println("✓ Downloaded page " + pageNum);
            pageNum++;
        }
        
        // Sort files by page number to ensure correct order
        pngFiles.sort((a, b) -> {
            int pageA = extractPageNumber(a);
            int pageB = extractPageNumber(b);
            return Integer.compare(pageA, pageB);
        });
        
        return pngFiles;
    }
    
    private static int extractPageNumber(String filePath) {
        // Extract page number from filename like "temp_pages/page_0001.png"
        Pattern pagePattern = Pattern.compile("page_(\\d+)");
        Matcher matcher = pagePattern.matcher(filePath);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }
    
    private static String replacePageNumber(String curlCommand, int pageNum) {
        // Replace page=X with page=Y in the curl command
        Pattern pagePattern = Pattern.compile("page=\\d+");
        return pagePattern.matcher(curlCommand).replaceFirst("page=" + pageNum);
    }
    
    private static boolean executeCurl(String curlCommand, String outputFile) throws IOException, InterruptedException {
        // Execute curl command and save output to file
        // Append -o flag to save output
        String fullCommand = curlCommand + " -o '" + outputFile + "'";
        
        ProcessBuilder pb = new ProcessBuilder("sh", "-c", fullCommand);
        pb.redirectErrorStream(true);
        
        Process process = pb.start();
        int exitCode = process.waitFor();
        
        // Check if file was created and has content
        File file = new File(outputFile);
        return exitCode == 0 && file.exists() && file.length() > 0;
    }
    
    private static boolean isValidPng(String filePath) {
        try {
            byte[] header = Files.readAllBytes(Paths.get(filePath));
            if (header.length < 8) {
                return false;
            }
            // Check PNG signature: 89 50 4E 47
            return header[0] == (byte)0x89 && 
                   header[1] == 'P' && 
                   header[2] == 'N' && 
                   header[3] == 'G';
        } catch (IOException e) {
            return false;
        }
    }
}

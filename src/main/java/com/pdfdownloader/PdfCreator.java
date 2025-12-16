package com.pdfdownloader;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class PdfCreator {
    
    public static void createPdf(List<String> pngFiles, String outputPath) throws IOException {
        if (pngFiles.isEmpty()) {
            throw new IllegalArgumentException("No images to create PDF");
        }
        
        System.out.println("\nCreating PDF with " + pngFiles.size() + " pages...");
        
        try (PDDocument document = new PDDocument()) {
            for (int i = 0; i < pngFiles.size(); i++) {
                String pngFile = pngFiles.get(i);
                
                // Read image
                BufferedImage bufferedImage = ImageIO.read(new File(pngFile));
                if (bufferedImage == null) {
                    System.err.println("Warning: Could not read image " + (i + 1));
                    continue;
                }
                
                // Convert to PDImageXObject (lossless)
                PDImageXObject pdImage = LosslessFactory.createFromImage(document, bufferedImage);
                
                // Create page with image dimensions
                float width = pdImage.getWidth();
                float height = pdImage.getHeight();
                PDPage page = new PDPage(new PDRectangle(width, height));
                document.addPage(page);
                
                // Draw image on page (full size, no scaling)
                try (PDPageContentStream contentStream = new PDPageContentStream(
                        document, page, PDPageContentStream.AppendMode.OVERWRITE, false)) {
                    contentStream.drawImage(pdImage, 0, 0, width, height);
                }
                
                System.out.println("✓ Processed page " + (i + 1) + "/" + pngFiles.size());
            }
            
            // Ensure output directory exists (if path has a parent directory)
            Path outputFilePath = Paths.get(outputPath);
            Path parentDir = outputFilePath.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
            }
            
            // Save PDF
            document.save(outputPath);
            System.out.println("✅ PDF saved: " + outputPath);
        }
    }
}


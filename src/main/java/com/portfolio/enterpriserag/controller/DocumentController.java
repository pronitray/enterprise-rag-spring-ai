package com.portfolio.enterpriserag.controller;

import com.portfolio.enterpriserag.service.DocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadPdf(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty())
            return ResponseEntity.badRequest().body("Please select a file to upload.");

        if (!"application/pdf".equals(file.getContentType())) {
            return ResponseEntity.badRequest().body("Only PDF Files are currently supported.");
        }

        try {
            int chunkCount = documentService.processDocument(file.getResource());
            return ResponseEntity.ok("Successfully chunked, vectorized, and saved " + chunkCount + " segments to the database.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Failed to process PDF: " + e.getMessage());
        }
    }
}

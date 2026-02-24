package com.portfolio.enterpriserag.util;

import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;

public class OverlappingTextSplitter implements Function<List<Document>, List<Document>> {

    private final int chunkSizeChars;
    private final int overlapChars;

    public OverlappingTextSplitter(int chunkSizeChars, int overlapChars) {
        if (overlapChars >= chunkSizeChars) {
            throw new IllegalArgumentException("Overlap cannot be larger than the chunk size.");
        }
        this.chunkSizeChars = chunkSizeChars;
        this.overlapChars = overlapChars;
    }

    @Override
    public List<Document> apply(List<Document> documents) {
        List<Document> chunkedDocs = new ArrayList<>();

        for (Document doc : documents) {
            String text = doc.getText();
            if (text == null || text.trim().isEmpty()) continue;

            int start = 0;
            while (start < text.length()) {
                int end = Math.min(start + chunkSizeChars, text.length());

                String chunkText = text.substring(start, end).trim();

                chunkedDocs.add(new Document(chunkText, new HashMap<>(doc.getMetadata())));

                start += (chunkSizeChars - overlapChars);
            }
        }
        return chunkedDocs;
    }
}
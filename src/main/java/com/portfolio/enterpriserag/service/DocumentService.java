package com.portfolio.enterpriserag.service;

import com.portfolio.enterpriserag.util.OverlappingTextSplitter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DocumentService {
    private static final Logger logger = LoggerFactory.getLogger(DocumentService.class);
    private final VectorStore vectorStore;

    public DocumentService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int processDocument(Resource fileResource) {
        TikaDocumentReader tikaDocumentReader = new TikaDocumentReader(fileResource);
        List<Document> rawDocument = tikaDocumentReader.get();

        OverlappingTextSplitter textSplitter = new OverlappingTextSplitter(1200, 200);
        List<Document> chunkedDocuments = textSplitter.apply(rawDocument);

        logger.info("Custom splitter divided document into {} overlapping chunks.", chunkedDocuments.size());

        int successfulSaves = 0;
        for (Document chunk : chunkedDocuments) {
            try {
                vectorStore.accept(List.of(chunk));
                successfulSaves++;
            } catch (Exception e) {
                logger.warn("Skipped a chunk. Error: {}", e.getMessage());
            }
        }
        return successfulSaves;
    }
}

package com.portfolio.enterpriserag.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.rag.Query;
import org.springframework.ai.rag.preretrieval.query.transformation.QueryTransformer;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;

@Service
public class ChatService {
    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    private final ChatMemory chatMemory = MessageWindowChatMemory.builder()
            .chatMemoryRepository(new InMemoryChatMemoryRepository())
            .maxMessages(20)
            .build();

    public ChatService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder) {
        this.vectorStore = vectorStore;

        // 1. The Blazing-Fast Programmatic Interceptor
        // 0-second execution time. No LLM hallucinations.
        QueryTransformer fastRewriter = (query) -> {
            // ONLY append domain keywords, NO instructions!
            String dynamicQuery = query.text() + " Mahabharata character biography, backstory, and family role";

            System.out.println("================ FAST QUERY AUGMENTATION ================");
            System.out.println("Augmented: " + dynamicQuery);
            return new Query(dynamicQuery);
        };

        // 2. Reduce the chunks to 5 to speed up the LLM reading time
        VectorStoreDocumentRetriever documentRetriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .topK(10)
                .build();

        // 3. Assemble the Advisor
        RetrievalAugmentationAdvisor advancedRagAdvisor = RetrievalAugmentationAdvisor.builder()
                .queryTransformers(fastRewriter)
                .documentRetriever(documentRetriever)
                .build();

        this.chatClient = chatClientBuilder
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        advancedRagAdvisor
                )
                .build();
    }

    public List<String> searchDatabase(String userQuery) {
        List<Document> results = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(userQuery)
                        .topK(5)
                        .build()
        );

        return results.stream()
                .map(Document::getText)
                .toList();
    }

    public Flux<String> generateStreamAnswer(String userQuery, String conversationId) {
        String systemPrompt = """
            You are a highly accurate and engaging historian. You will answer the user's question using ONLY the provided DOCUMENT CONTEXT.
            
            To prevent mixing up complex character relationships, you must adhere to this thought process:
            1. VERIFY: Carefully trace the exact lineage in the text. Who is the father? Who is the mother? Who is divine? Who is human?
            2. ISOLATE: Do not assume relationships based on proximity. If two characters are in the same scene, do not assume they are parent and child unless explicitly stated.
            3. DRAFT: Write an engaging 3 to 4 sentence biography based strictly on your verified facts.
            
            Do not guess. Do not hallucinate. Tell an engaging story using only the truth found in the context.
            """;


        return chatClient.prompt()
                .system(systemPrompt)
                .user(userQuery)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
    }
}

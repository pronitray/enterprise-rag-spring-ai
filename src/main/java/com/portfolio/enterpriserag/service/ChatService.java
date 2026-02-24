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

import java.util.List;

@Service
public class ChatService {
    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    private final ChatMemory chatMemory = MessageWindowChatMemory.builder()
            .chatMemoryRepository(new InMemoryChatMemoryRepository())
            .maxMessages(20)
            .build();

    public ChatService(VectorStore vectorStore, ChatClient.Builder chatClientBuilder, ChatModel chatModel) {
        this.vectorStore = vectorStore;

        ChatClient.Builder cleanExpanderBuilder = ChatClient.builder(chatModel);

        QueryTransformer customRewriter = (query) -> {
            String rewritePrompt = """
                You are a precision enterprise search query optimizer. 
                Take the user's search term and output 3 to 5 highly targeted keywords to search a document about the Mahabharata.
                
                CRITICAL RULES:
                1. Focus ONLY on the primary subject of the user's query.
                2. Do NOT add the names of other characters or broad concepts unless they are explicitly present in the user's original search.
                3. Use synonyms, specific titles, or direct attributes of the subject.
                4. Return ONLY a single line of space-separated keywords.
                
                User Search: %s
                """.formatted(query.text());

            String expandedText = cleanExpanderBuilder.build()
                    .prompt()
                    .user(rewritePrompt)
                    .call()
                    .content();

            System.out.println("================ AI QUERY EXPANSION ================");
            System.out.println("Original: " + query.text());
            System.out.println("Expanded: " + expandedText);
            System.out.println("====================================================");

            return new Query(expandedText);
        };

        VectorStoreDocumentRetriever documentRetriever = VectorStoreDocumentRetriever.builder()
                .vectorStore(vectorStore)
                .topK(15)
                .build();

        RetrievalAugmentationAdvisor advancedRagAdvisor = RetrievalAugmentationAdvisor.builder()
                .queryTransformers(customRewriter) // Injected here!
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

    public String generateAnswer(String userQuery, String conversationId) {
        String systemPrompt = """
                You are a helpful and analytical data extraction assistant.
                Use ONLY the provided DOCUMENT CONTEXT and your CONVERSATION HISTORY to answer the user's question.
                
                RULES:
                1. You are allowed to synthesize, summarize, and combine facts found within the context.
                2. Do NOT use outside knowledge or prior training.
                3. If the context is completely irrelevant and contains no clues to the user's question, politely explain that the document doesn't contain the answer.
                """;


        return chatClient.prompt()
                .system(systemPrompt)
                .user(userQuery)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
}

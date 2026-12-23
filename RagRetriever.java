package com.gatepass.rag;

import com.gatepass.entity.DocType;
import com.gatepass.entity.RagDocument;
import com.gatepass.exception.ApiException;
import com.gatepass.repository.RagDocumentRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Step 2 of RAG ("retrieval"): find the few documents most relevant to the question.
 * Two separate pools are searched:
 *   - public flights that have not departed
 *   - the signed-in user's OWN tickets (the SQL itself filters by user id; other users' tickets are never loaded)
 */
@Service
@RequiredArgsConstructor
public class RagRetriever {

    private static final Logger log = LoggerFactory.getLogger(RagRetriever.class);
    static final int FLIGHT_TOP_K = 8;
    static final int TICKET_TOP_K = 5;

    private final RagDocumentRepository docs;
    private final GeminiClient gemini;
    private final Clock clock;

    public List<RetrievedDoc> retrieve(Long userId, String question) {
        LocalDateTime now = LocalDateTime.now(clock);
        float[] queryVector = embedQuestion(question);
        Set<String> queryTokens = HybridScorer.queryTokens(question, now.toLocalDate());

        List<RagDocument> flightPool = docs.findByTypeAndRelevantUntilAfter(DocType.FLIGHT, now);
        List<RagDocument> ticketPool = docs.findByTypeAndUserIdOrderByUpdatedAtDesc(DocType.TICKET, userId);

        List<RetrievedDoc> result = new ArrayList<>(rank(ticketPool, queryVector, queryTokens, TICKET_TOP_K));
        result.addAll(rank(flightPool, queryVector, queryTokens, FLIGHT_TOP_K));
        return result;
    }

    private float[] embedQuestion(String question) {
        try {
            return gemini.embedQuery(question);
        } catch (ApiException e) {
            log.warn("Query embedding failed, falling back to keyword-only retrieval: {}", e.getMessage());
            return null;
        }
    }

    private List<RetrievedDoc> rank(List<RagDocument> pool, float[] queryVector, Set<String> queryTokens, int k) {
        Comparator<RetrievedDoc> byScore = Comparator.comparingDouble((RetrievedDoc r) -> r.score()).reversed();
        Comparator<RetrievedDoc> byTime = Comparator.comparing((RetrievedDoc r) -> r.doc().getRelevantUntil(),
                Comparator.nullsLast(Comparator.naturalOrder()));
        return pool.stream()
                .map(d -> new RetrievedDoc(d, HybridScorer.score(
                        queryVector, queryTokens,
                        d.getEmbedding() == null ? null : VectorUtils.toFloats(d.getEmbedding()),
                        HybridScorer.tokens(d.getContent()))))
                .sorted(byScore.thenComparing(byTime))
                .limit(k)
                .toList();
    }
}

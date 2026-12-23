package com.gatepass.rag;

import com.gatepass.entity.Booking;
import com.gatepass.entity.DocType;
import com.gatepass.entity.Flight;
import com.gatepass.entity.RagDocument;
import com.gatepass.exception.ApiException;
import com.gatepass.repository.RagDocumentRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Keeps the chatbot's knowledge in step with the database.
 *  - sync*()      : rewrites a document's TEXT inside the same transaction as the booking (instant, no AI call),
 *                   so the chatbot can never show stale seats or a stale ticket status.
 *  - embedPending : computes vectors for documents that do not have one yet (background, after commit).
 */
@Service
@RequiredArgsConstructor
public class RagIndexer {

    private static final Logger log = LoggerFactory.getLogger(RagIndexer.class);
    private static final int BATCH_SIZE = 50;

    private final RagDocumentRepository docs;
    private final GeminiClient gemini;
    private final Clock clock;

    @Transactional
    public void syncFlight(Flight f) {
        RagDocument d = docs.findByTypeAndRefId(DocType.FLIGHT, f.getId()).orElseGet(RagDocument::new);
        fillFlight(d, f);
        docs.save(d);
    }

    /** Used by the seeder for brand-new flights (no existing documents to look up). */
    @Transactional
    public void syncFlightsBulk(List<Flight> flights) {
        docs.saveAll(flights.stream().map(f -> {
            RagDocument d = new RagDocument();
            fillFlight(d, f);
            return d;
        }).toList());
    }

    @Transactional
    public void syncTicket(Booking b) {
        RagDocument d = docs.findByTypeAndRefId(DocType.TICKET, b.getId()).orElseGet(RagDocument::new);
        d.setType(DocType.TICKET);
        d.setRefId(b.getId());
        d.setUserId(b.getUser().getId());   // <- ownership: only this user's chat can ever retrieve it
        d.setTitle(RagDocumentFactory.ticketTitle(b));
        d.setContent(RagDocumentFactory.ticketText(b));
        d.setRelevantUntil(null);
        d.setUpdatedAt(LocalDateTime.now(clock));
        docs.save(d);
    }

    @Async
    public void embedPendingAsync() {
        embedPending();
    }

    /** Embeds every document that has no vector yet, 50 per API call. Safe to call repeatedly. */
    public synchronized void embedPending() {
        if (!gemini.isConfigured()) {
            log.warn("GEMINI_API_KEY not set: skipping embeddings (chatbot will use keyword search only)");
            return;
        }
        while (true) {
            List<RagDocument> pending = docs.findByEmbeddingIsNull(PageRequest.of(0, BATCH_SIZE));
            if (pending.isEmpty()) {
                return;
            }
            try {
                List<float[]> vectors = gemini.embedDocuments(pending.stream().map(RagDocument::getContent).toList());
                if (vectors.size() != pending.size()) {
                    log.warn("Embedding batch size mismatch ({} != {}); will retry later", vectors.size(), pending.size());
                    return;
                }
                for (int i = 0; i < pending.size(); i++) {
                    docs.updateEmbedding(pending.get(i).getId(), VectorUtils.toBytes(vectors.get(i)));
                }
                log.info("Embedded {} documents", pending.size());
                Thread.sleep(300); // stay friendly to API rate limits
            } catch (ApiException e) {
                log.warn("Embedding batch failed, will retry on next change or restart: {}", e.getMessage());
                return;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void fillFlight(RagDocument d, Flight f) {
        d.setType(DocType.FLIGHT);
        d.setRefId(f.getId());
        d.setUserId(null);                  // flights are public
        d.setTitle(RagDocumentFactory.flightTitle(f));
        d.setContent(RagDocumentFactory.flightText(f));
        d.setRelevantUntil(f.getDepartureTime());
        d.setUpdatedAt(LocalDateTime.now(clock));
    }
}

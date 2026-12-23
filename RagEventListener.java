package com.gatepass.rag;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RagEventListener {

    private final RagIndexer indexer;

    /** AFTER_COMMIT: the slow AI call never runs inside the booking transaction or while rows are locked. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onContentChanged(RagContentChangedEvent event) {
        indexer.embedPendingAsync();
    }
}

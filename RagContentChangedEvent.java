package com.gatepass.rag;

/** Published inside a booking/cancel transaction. Triggers embedding of new documents after the commit. */
public record RagContentChangedEvent() {
}

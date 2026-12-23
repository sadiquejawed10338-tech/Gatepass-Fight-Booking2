package com.gatepass.rag;

import com.gatepass.entity.RagDocument;

public record RetrievedDoc(RagDocument doc, double score) {
}

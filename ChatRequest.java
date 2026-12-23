package com.gatepass.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ChatRequest(
        @NotBlank(message = "Type a question") @Size(max = 500, message = "Keep your question under 500 characters")
        String message,

        @Size(max = 6, message = "Too much chat history") List<@Valid ChatTurn> history) {
}

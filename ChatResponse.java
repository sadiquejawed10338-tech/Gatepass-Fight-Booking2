package com.gatepass.dto;

import java.util.List;

/** reply = the answer; sources = which flights / tickets the answer was grounded on (shown in the UI). */
public record ChatResponse(String reply, List<String> sources) {
}

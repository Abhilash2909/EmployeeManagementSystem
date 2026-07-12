package com.abhi.employment.ai;

import com.abhi.employment.ai.dto.AiChatRequestDto;
import com.abhi.employment.ai.dto.AiChatResponseDto;
import com.abhi.employment.ai.dto.AiInsightsResponseDto;
import com.abhi.employment.ai.dto.AiSearchRequestDto;
import com.abhi.employment.ai.dto.AiSearchResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "AI", description = "AI-powered features backed by a local Ollama LLM")
@SecurityRequirement(name = "bearerAuth")
public class AiController {

    private final AiService aiService;

    @Operation(summary = "Natural-language employee search",
            description = "Converts a plain-English query into structured filters and returns matching employees.")
    @PostMapping("/search")
    public ResponseEntity<AiSearchResponseDto> search(@Valid @RequestBody AiSearchRequestDto request) {
        int pageNo = request.getPageNo() != null ? request.getPageNo() : 0;
        int pageSize = request.getPageSize() != null ? request.getPageSize() : 10;
        return ResponseEntity.ok(aiService.search(request.getQuery(), pageNo, pageSize));
    }

    @Operation(summary = "HR assistant chat",
            description = "Ask questions about the workforce; answered from aggregate data only.")
    @PostMapping("/chat")
    public ResponseEntity<AiChatResponseDto> chat(@Valid @RequestBody AiChatRequestDto request) {
        String reply = aiService.chat(request.getMessage());
        return ResponseEntity.ok(AiChatResponseDto.builder().reply(reply).build());
    }

    @Operation(summary = "Workforce & attrition insights",
            description = "Generates an AI narrative from aggregate workforce statistics. ADMIN/MANAGER only.")
    @GetMapping("/insights")
    public ResponseEntity<AiInsightsResponseDto> insights() {
        return ResponseEntity.ok(aiService.insights());
    }
}

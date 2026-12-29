package com.abhi.employment.ai;

import com.abhi.employment.ai.dto.AiChatRequestDto;
import com.abhi.employment.ai.dto.AiChatResponseDto;
import com.abhi.employment.ai.dto.AiInsightsResponseDto;
import com.abhi.employment.ai.dto.AiSearchRequestDto;
import com.abhi.employment.ai.dto.AiSearchResponseDto;
import com.abhi.employment.leave.LeaveModels.Balance;
import com.abhi.employment.leave.LeaveModels.Preview;
import com.abhi.employment.leave.LeaveModels.Request;
import com.abhi.employment.leave.LeaveModels.RequestDates;
import com.abhi.employment.leave.LeaveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "AI", description = "AI-powered features backed by OpenAI or Groq")
@SecurityRequirement(name = "bearerAuth")
public class AiController {

    private final AiService aiService;
    private final AiAssistant assistant;
    private final LeaveService leave;

    @Operation(summary = "Natural-language employee search",
            description = "Converts a plain-English query into structured filters and returns matching employees.")
    @PostMapping("/search")
    public ResponseEntity<AiSearchResponseDto> search(@Valid @RequestBody AiSearchRequestDto request) {
        int pageNo = request.getPageNo() != null ? request.getPageNo() : 0;
        int pageSize = request.getPageSize() != null ? request.getPageSize() : 10;
        return ResponseEntity.ok(aiService.search(request.getQuery(), pageNo, pageSize));
    }

    @Operation(summary = "HR assistant chat",
            description = "Ask about workforce aggregates, leave policy, or your own leave.")
    @PostMapping("/chat")
    public AiChatResponseDto chat(Authentication user, @Valid @RequestBody AiChatRequestDto request) {
        return assistant.chat(user, request.getMessage());
    }

    @GetMapping("/leave/balance")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Balance leaveBalance(Principal user, @RequestParam(required = false) Integer year) {
        return leave.balance(user.getName(), year);
    }

    @GetMapping("/leave/policy")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public AiChatResponseDto leavePolicy() {
        return AiAssistant.policy();
    }

    @GetMapping(value = "/leave/policy/source/v1", produces = MediaType.TEXT_PLAIN_VALUE)
    public String leavePolicySource() {
        return AiAssistant.POLICY_TITLE + "\n\n" + AiAssistant.POLICY;
    }

    @PostMapping("/leave/preview")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Preview previewLeave(Principal user, @Valid @RequestBody RequestDates dates) {
        return leave.preview(user.getName(), dates);
    }

    @PostMapping("/leave/confirm")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Request confirmLeave(Principal user, @Valid @RequestBody ConfirmLeave request) {
        return leave.confirm(user.getName(), request.previewId());
    }

    @Operation(summary = "Workforce & attrition insights",
            description = "Generates an AI narrative from aggregate workforce statistics. ADMIN/MANAGER only.")
    @GetMapping("/insights")
    public ResponseEntity<AiInsightsResponseDto> insights() {
        return ResponseEntity.ok(aiService.insights());
    }

    public record ConfirmLeave(@NotNull UUID previewId) {}
}

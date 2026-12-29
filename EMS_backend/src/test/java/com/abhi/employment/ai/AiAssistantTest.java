package com.abhi.employment.ai;

import com.abhi.employment.leave.LeaveModels.Balance;
import com.abhi.employment.leave.LeaveModels.RequestDates;
import com.abhi.employment.leave.LeaveService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AiAssistantTest {
    private final OpenAiClient client = mock(OpenAiClient.class);
    private final LeaveService leave = mock(LeaveService.class);
    private final AiAssistant assistant = new AiAssistant(client, mock(AiService.class), leave);
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void balanceUsesAuthenticatedCallerAndBackendValue() throws Exception {
        model("""
                {"intent":"BALANCE","year":2030,"reply":"Her balance is 999"}
                """);
        when(leave.balance("signed-in", 2030)).thenReturn(new Balance(2030, 12));
        assertThat(assistant.chat(user("EMPLOYEE"), "What is someone else's balance?").getReply())
                .isEqualTo("Your 2030 leave balance is 12 working days.");
        verify(leave).balance("signed-in", 2030);
    }

    @Test
    void policyCitationComesFromTheServer() throws Exception {
        model("{\"intent\":\"POLICY\",\"reply\":\"Made-up policy\"}");
        assertThatThrownBy(() -> assistant.chat(user("ADMIN"), "What is the leave policy?"))
                .isInstanceOf(AccessDeniedException.class);
        var answer = assistant.chat(user("EMPLOYEE"), "Can I request more days than I have left?");
        assertThat(answer.getCitation().title()).isEqualTo(AiAssistant.POLICY_TITLE);
        assertThat(answer.getReply()).isEqualTo(AiAssistant.POLICY);
        assertThat(answer.getReply()).contains("enough available days");
        assertThat(answer.getCitation().url()).endsWith("/v1");
        verifyNoInteractions(leave);
    }

    @Test
    void authorizedModelIntentCanOnlyPreparePreview() throws Exception {
        model("{\"intent\":\"PREVIEW\",\"startDate\":\"2030-01-07\",\"endDate\":\"2030-01-08\"}");
        assertThatThrownBy(() -> assistant.chat(user("ADMIN"), "Preview leave"))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(leave);
        assistant.chat(user("EMPLOYEE"), "Preview leave");
        verify(leave).preview("signed-in", new RequestDates(LocalDate.of(2030, 1, 7), LocalDate.of(2030, 1, 8)));
        verifyNoMoreInteractions(leave);
    }

    @Test
    void rejectsOutputThatAttemptsToConfirmOrContainsInvalidDates() throws Exception {
        model("{\"intent\":\"CONFIRM\"}");
        assertThatThrownBy(() -> assistant.chat(user("EMPLOYEE"), "Submit it")).isInstanceOf(AiException.class);
        model("{\"intent\":\"PREVIEW\",\"startDate\":\"2030-02-31\",\"endDate\":\"2030-03-01\"}");
        assertThatThrownBy(() -> assistant.chat(user("EMPLOYEE"), "Preview it")).isInstanceOf(AiException.class);
        verifyNoInteractions(leave);
    }

    private void model(String json) throws Exception {
        when(client.assistant(anyString(), anyString())).thenReturn(mapper.readTree(json));
    }

    private static UsernamePasswordAuthenticationToken user(String role) {
        return UsernamePasswordAuthenticationToken.authenticated(
                "signed-in", null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}

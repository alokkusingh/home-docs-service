package com.alok.home.audit;

import com.alok.home.commons.audit.client.AuditEventClient;
import com.alok.home.commons.audit.model.AuditEventCategory;
import com.alok.home.commons.audit.model.AuditOutcome;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ApiAuditInterceptorTest {

    private final AuditEventClient auditEventClient = mock(AuditEventClient.class);
    private final ApiAuditInterceptor interceptor = new ApiAuditInterceptor(auditEventClient);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void recordsAuthenticatedSuccessUsingRouteTemplateWithoutQueryValues() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "user@example.com",
                        "unused",
                        List.of(new SimpleGrantedAuthority("ROLE_USER"))
                )
        );
        HttpServletRequest request = request("GET", "/notes/content", "path=private/notes.md");
        HttpServletResponse response = response(200);

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(auditEventClient).record(argThat(event ->
                event.actor().equals("user@example.com")
                        && event.category() == AuditEventCategory.API_CALL
                        && event.source().equals("home-docs-service")
                        && event.action().equals("GET /notes/content")
                        && event.httpMethod().equals("GET")
                        && event.requestPath().equals("/notes/content")
                        && event.outcome() == AuditOutcome.SUCCESS
                        && event.statusCode() == 200));
    }

    @Test
    void recordsHttpErrorsAsAnonymousFailures() {
        HttpServletRequest request = request("GET", "/pdfs/stream", "path=confidential.pdf");
        HttpServletResponse response = response(403);

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(auditEventClient).record(argThat(event ->
                event.actor().equals("anonymous")
                        && event.action().equals("GET /pdfs/stream")
                        && event.outcome() == AuditOutcome.FAILURE
                        && event.statusCode() == 403));
    }

    @Test
    void recordsHandlerExceptionsAsFailures() {
        HttpServletRequest request = request("GET", "/notes/tree", null);
        HttpServletResponse response = response(200);

        interceptor.afterCompletion(request, response, new Object(), new IllegalStateException("failed"));

        verify(auditEventClient).record(argThat(event ->
                event.outcome() == AuditOutcome.FAILURE && event.statusCode() == 200));
    }

    private HttpServletRequest request(String method, String route, String query) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getMethod()).thenReturn(method);
        when(request.getQueryString()).thenReturn(query);
        when(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE)).thenReturn(route);
        return request;
    }

    private HttpServletResponse response(int status) {
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getStatus()).thenReturn(status);
        return response;
    }
}
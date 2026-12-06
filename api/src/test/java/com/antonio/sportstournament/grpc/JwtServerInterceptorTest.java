package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.security.JwtService;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.Status;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class JwtServerInterceptorTest {

    @Test
    void missingBearerTokenIsRejectedAsUnauthenticated() {
        JwtServerInterceptor interceptor = new JwtServerInterceptor(mock(JwtService.class));
        ServerCall<String, String> call = mock(ServerCall.class);
        ServerCallHandler<String, String> next = mock(ServerCallHandler.class);

        interceptor.interceptCall(call, new Metadata(), next);

        ArgumentCaptor<Status> status = ArgumentCaptor.forClass(Status.class);
        verify(call).close(status.capture(), any(Metadata.class));
        assertEquals(Status.Code.UNAUTHENTICATED, status.getValue().getCode());
        verifyNoInteractions(next);
    }
}

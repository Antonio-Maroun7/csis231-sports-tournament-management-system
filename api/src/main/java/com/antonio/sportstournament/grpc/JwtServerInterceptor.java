package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.security.JwtService;
import io.jsonwebtoken.JwtException;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

/**
 * Requires a valid existing JWT in the gRPC {@code authorization} metadata.
 */
@Component
@GlobalServerInterceptor
public class JwtServerInterceptor implements ServerInterceptor {
    private static final Metadata.Key<String> AUTHORIZATION =
            Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);

    private final JwtService jwtService;

    /**
     * Creates the interceptor using the application's JWT validator.
     *
     * @param jwtService the existing JWT service
     */
    public JwtServerInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    /**
     * Validates bearer metadata and rejects missing or invalid tokens as UNAUTHENTICATED.
     *
     * @param call the gRPC server call
     * @param headers the incoming metadata
     * @param next the next server-call handler
     * @param <ReqT> the RPC request type
     * @param <RespT> the RPC response type
     * @return the next call listener, or an empty listener after rejection
     */
    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(ServerCall<ReqT, RespT> call,
                                                                 Metadata headers,
                                                                 ServerCallHandler<ReqT, RespT> next) {
        String authorization = headers.get(AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            call.close(Status.UNAUTHENTICATED.withDescription("A bearer token is required"), new Metadata());
            return new ServerCall.Listener<>() { };
        }
        String token = authorization.substring("Bearer ".length()).trim();
        try {
            String subject = jwtService.extractUsername(token);
            if (subject == null || subject.isBlank()) {
                throw new IllegalArgumentException("The bearer token has no subject");
            }
        } catch (JwtException | IllegalArgumentException exception) {
            call.close(Status.UNAUTHENTICATED.withDescription("The bearer token is invalid"), new Metadata());
            return new ServerCall.Listener<>() { };
        }
        return next.startCall(call, headers);
    }
}

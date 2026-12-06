package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.exception.BadRequestException;
import com.antonio.sportstournament.exception.ConflictException;
import com.antonio.sportstournament.exception.ForbiddenException;
import com.antonio.sportstournament.exception.ResourceNotFoundException;
import io.grpc.Status;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.server.exception.GrpcExceptionHandler;

import java.time.DateTimeException;

/**
 * Maps the existing REST service exceptions to equivalent gRPC status codes.
 */
@Configuration
public class GrpcExceptionConfiguration {

    /**
     * Converts business-rule failures to stable gRPC statuses and leaves unknown failures to Spring gRPC.
     *
     * @return the domain exception mapper
     */
    @Bean
    public GrpcExceptionHandler grpcExceptionHandler() {
        return exception -> {
            if (exception instanceof ResourceNotFoundException) {
                return Status.NOT_FOUND.withDescription(exception.getMessage()).withCause(exception).asException();
            }
            if (exception instanceof ForbiddenException) {
                return Status.PERMISSION_DENIED.withDescription(exception.getMessage()).withCause(exception).asException();
            }
            if (exception instanceof ConflictException) {
                return Status.FAILED_PRECONDITION.withDescription(exception.getMessage()).withCause(exception).asException();
            }
            if (exception instanceof BadRequestException || exception instanceof IllegalArgumentException
                    || exception instanceof DateTimeException) {
                return Status.INVALID_ARGUMENT.withDescription(exception.getMessage()).withCause(exception).asException();
            }
            return null;
        };
    }
}

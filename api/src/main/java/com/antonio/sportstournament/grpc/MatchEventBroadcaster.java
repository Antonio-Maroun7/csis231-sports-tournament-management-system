package com.antonio.sportstournament.grpc;

import com.antonio.sportstournament.grpc.proto.MatchEvent;
import com.antonio.sportstournament.match.MatchChangedEvent;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Delivers committed match changes to active tournament streams.
 */
@Component
public class MatchEventBroadcaster {
    private static final Logger logger = LoggerFactory.getLogger(MatchEventBroadcaster.class);

    private final ConcurrentHashMap<Long, CopyOnWriteArrayList<Subscription>> subscriptions = new ConcurrentHashMap<>();
    private final GrpcMapper mapper;

    /**
     * Creates the broadcaster using the shared proto mapper.
     *
     * @param mapper converts match snapshots to their gRPC representation
     */
    public MatchEventBroadcaster(GrpcMapper mapper) {
        this.mapper = mapper;
    }

    /**
     * Registers a stream for one tournament and removes it when the client disconnects.
     *
     * @param tournamentId the tournament to watch
     * @param observer the server-streaming response observer
     */
    public void subscribe(Long tournamentId, StreamObserver<MatchEvent> observer) {
        if (!(observer instanceof ServerCallStreamObserver<?> serverObserver)) {
            throw new IllegalArgumentException("WatchMatches requires a gRPC server stream observer");
        }
        CopyOnWriteArrayList<Subscription> tournamentSubscriptions =
                subscriptions.computeIfAbsent(tournamentId, ignored -> new CopyOnWriteArrayList<>());
        Subscription subscription = new Subscription(observer, serverObserver);
        tournamentSubscriptions.add(subscription);
        serverObserver.setOnCancelHandler(() -> remove(tournamentId, tournamentSubscriptions, subscription));
        if (serverObserver.isCancelled()) {
            remove(tournamentId, tournamentSubscriptions, subscription);
        }
    }

    /**
     * Publishes a match event to subscribers only after the transaction commits.
     *
     * @param event the committed match change
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publishAfterCommit(MatchChangedEvent event) {
        CopyOnWriteArrayList<Subscription> tournamentSubscriptions = subscriptions.get(event.tournamentId());
        if (tournamentSubscriptions == null) {
            return;
        }
        MatchEvent protoEvent = mapper.toProto(event);
        for (Subscription subscription : tournamentSubscriptions) {
            synchronized (subscription) {
                if (subscription.callObserver.isCancelled()) {
                    remove(event.tournamentId(), tournamentSubscriptions, subscription);
                    continue;
                }
                try {
                    subscription.observer.onNext(protoEvent);
                } catch (RuntimeException exception) {
                    logger.warn("Removing a failed live-match stream for tournament {}", event.tournamentId(), exception);
                    remove(event.tournamentId(), tournamentSubscriptions, subscription);
                }
            }
        }
    }

    private void remove(Long tournamentId, CopyOnWriteArrayList<Subscription> tournamentSubscriptions,
                        Subscription subscription) {
        tournamentSubscriptions.remove(subscription);
        if (tournamentSubscriptions.isEmpty()) {
            subscriptions.remove(tournamentId, tournamentSubscriptions);
        }
    }

    private static final class Subscription {
        private final StreamObserver<MatchEvent> observer;
        private final ServerCallStreamObserver<?> callObserver;

        private Subscription(StreamObserver<MatchEvent> observer, ServerCallStreamObserver<?> callObserver) {
            this.observer = observer;
            this.callObserver = callObserver;
        }
    }
}

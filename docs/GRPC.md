# gRPC live tournament API

REST remains the main API for users, teams, players, tournaments, and registrations. gRPC is limited to the final-phase
tables (approved venues, venue availability, matches, and standings), where compact reads and a match-update stream are
useful to live clients.

The server listens on port `9090` by default. Override it with `GRPC_PORT`. The service is
`sportstournament.v1.TournamentLiveService` and exposes:

| RPC | Purpose |
| --- | --- |
| `ListApprovedVenues` | Lists venues approved for matches. |
| `CheckVenueAvailability` | Reuses the match service's venue-slot availability rules. |
| `ListMatches` | Lists a tournament's matches in date/time order. |
| `GetStandings` | Returns the tournament's ranked standings. |
| `WatchMatches` | Streams committed scheduled, rescheduled, cancelled, and result events for one tournament. |

Every RPC requires the same JWT used by REST, supplied as `authorization: Bearer <token>` metadata. With `grpcurl`
installed and the API running, set `JWT_TOKEN` to a valid session token and list approved venues:

```text
grpcurl -plaintext -H "authorization: Bearer %JWT_TOKEN%" -d "{}" localhost:9090 sportstournament.v1.TournamentLiveService/ListApprovedVenues
```

`WatchMatches` takes a `tournament_id`, for example:

```text
grpcurl -plaintext -H "authorization: Bearer %JWT_TOKEN%" -d "{\"tournament_id\": 1}" localhost:9090 sportstournament.v1.TournamentLiveService/WatchMatches
```

The server publishes match notifications only after the transaction commits, so a stream never announces a rolled-back
change.

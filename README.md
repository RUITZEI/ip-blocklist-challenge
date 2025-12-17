# muun-challenge

Lightweight service that given an IPV4 IP, it returns `true`/`false` whether the IP has been found in the blocklist provided by the [ipsum repository](https://github.com/stamparm/ipsum).

## High level architecture
![High level architecture](images/high_level.png)

### Implementation details

We're using the [BlockListCacheImpl.kt](src/main/kotlin/real/BlockListCacheImpl.kt) as single source of truth, which is accessed through the [BlocklistStorage]. It's currently implemented using a `HashSet` that guarantees O(1) time complexity for lookup operations, but the implementation could be easily swapped to use Redis/Valkey for a more robust solution. The cache is lazily initialized on the service's first request.

Fetched _Blocklist_ information is stored in Postgres, to guarantee that we're not constantly fetching from the remote source the same information everytime the service gets restarted, avoiding network latency on startup.

To make sure that we don't provide our clients with stale data, the [SanityCheckerService.kt](src/main/kotlin/real/service/SanityCheckerService.kt) takes in account the following aspects
* ETag comparison - detecting when remote data has changed
* Consecutive failure threshold - invalidating cache after too many sync failures
* Max data age - preventing use of data older than the configured threshold (60 minutes default)

To optimize network efficiency, the [BlocklistSyncService](src/main/kotlin/real/service/BlocklistSyncService.kt) leverages HTTP ETags for conditional requests. Before downloading the complete blocklist, we first retrieve the file's ETag and compare it against our cached version. This ensures we only transfer data when the upstream source has actually changed, significantly reducing bandwidth consumption. (  ~99.9% bandwidth reduction when the blocklist hasn't changed.) 

### Key Design Decisions

Since blocked IP detection may be critical to the business, we prioritize data freshness over availability. Two background services ensure our data stays current:

**BlocklistSyncService**
- Checks the blocklist every 15 minutes (configurable) using ETag validation.
- Only downloads the full list when changes are detected.
- Updates both the database and in-memory cache atomically.

**SanityCheckerService**
- Monitors the health of our upstream data source
- Tracks consecutive sync failures and invalidates our cache after reaching a threshold
- **Why this matters**: If GitHub is down or the blocklist becomes unavailable for an extended period, our cached data grows increasingly stale. Rather than silently serving outdated threat intelligence that could miss newly-blocked malicious IPs, we explicitly fail and return `null`—alerting consumers that our data reliability has degraded.

![High level sync_](images/sync_high_level.png)

### High level architecture design
Knowing blocked IPs could be critical to our business, so we want to make sure the data is as updated as possible.

### Data invalidation

### Out of scope
* Authentication

## Usage

Here's a list of features included in this project:

| Name                                               | Description                                                 |
| ----------------------------------------------------|------------------------------------------------------------- |
| [Koin](https://start.ktor.io/p/koin)               | Provides dependency injection                               |
| [Routing](https://start.ktor.io/p/routing-default) | Allows to define structured routes and associated handlers. |


## Building & running

### Pre-requistes

* [Docker](https://www.docker.com/get-started/)
* Java 22

### Building

To build or run the project, you'll first need to create your `.env` file. You may use the already existing template or just
provide your own:

`cp .env.example .env`

After that, you're ready to build the project:

`./gradlew jibDockerBuild`

and start it with:

`docker compose up -d `
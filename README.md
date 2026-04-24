# Westminster Campus REST API

A JAX-RS based REST service that powers the Smart Campus initiative at the
University of Westminster. The service exposes resources for managing
**rooms**, **sensors** and historical **sensor readings** through a clean,
versioned HTTP interface (`/api/v1`).

The whole project uses JAX-RS only (Jersey 3.x with the `jakarta.ws.rs`
namespace) running inside an embedded Jetty container. All data is held in
in-memory `ConcurrentHashMap` structures &mdash; **no database is used**, as
required by the coursework brief.

---

## API design overview

The API follows a resource-oriented layout, with one collection per domain
entity and a sub-resource for the historical reading log of each sensor:

| Method | Path                                          | Purpose |
|--------|-----------------------------------------------|---------|
| GET    | `/api/v1`                                     | Discovery document with metadata + HATEOAS links |
| GET    | `/api/v1/rooms`                               | List every room |
| POST   | `/api/v1/rooms`                               | Create a new room |
| GET    | `/api/v1/rooms/{roomId}`                      | Fetch a single room |
| DELETE | `/api/v1/rooms/{roomId}`                      | Decommission a room (blocked when sensors are still attached) |
| GET    | `/api/v1/sensors`                             | List every sensor |
| GET    | `/api/v1/sensors?type=CO2`                    | Filter sensors by type |
| POST   | `/api/v1/sensors`                             | Register a new sensor (its `roomId` must already exist) |
| GET    | `/api/v1/sensors/{sensorId}/readings`         | Reading history for a sensor |
| POST   | `/api/v1/sensors/{sensorId}/readings`         | Append a new reading (also refreshes `currentValue`) |

### Project layout

```
uk.ac.westminster.campus
├── ServerBootstrap          // entry point – starts the embedded Jetty server
├── RestConfig               // @ApplicationPath("/api/v1") – Jersey config
├── api/                     // JAX-RS resources
│   ├── DiscoveryEndpoint
│   ├── RoomsEndpoint
│   ├── SensorsEndpoint
│   └── ReadingsSubResource  // sub-resource located by SensorsEndpoint
├── domain/                  // POJOs: Room, Sensor, SensorReading
├── repo/                    // In-memory repositories (singletons)
│   ├── RoomRepository
│   ├── SensorRepository
│   └── ReadingRepository
├── errors/                  // Custom exceptions + ApiErrorPayload DTO
│   └── mappers/             // ExceptionMapper providers (409, 422, 403, 500)
└── observability/
    └── AccessLogFilter      // request + response logging filter
```

### Error model

| Scenario                                                       | Status | Exception                          |
|----------------------------------------------------------------|--------|------------------------------------|
| Deleting a room that still has sensors                         | 409    | `RoomNotEmptyException`            |
| Creating a sensor with an unknown `roomId`                     | 422    | `LinkedResourceNotFoundException`  |
| Posting a reading to a sensor in `MAINTENANCE`                 | 403    | `SensorUnavailableException`       |
| Anything unexpected (NPE, IOOBE, ...)                          | 500    | catch-all `FallbackThrowableMapper`|

Every error response is serialised through a single `ApiErrorPayload` DTO,
so the JSON shape is identical regardless of the underlying exception.

---

## How to build and run

### Prerequisites

- **JDK 11** or newer
- **Maven 3.6+**

### Build

```bash
git clone <repo-url>
cd campus-rest-api
mvn clean package
```

### Launch the server

```bash
mvn exec:java -Dexec.mainClass=uk.ac.westminster.campus.ServerBootstrap
```

You should see:

```
============================================
 Westminster Campus REST API is up
 Listening on: http://localhost:8080/api/v1/
 Press Ctrl+C to terminate.
============================================
```

The base URL is **`http://localhost:8080/api/v1`**.

---

## Sample `curl` commands

> Tested on Windows with `curl` shipped in PowerShell / Git Bash.

**1. Discovery endpoint**
```bash
curl http://localhost:8080/api/v1
```

**2. Create a room**
```bash
curl -X POST http://localhost:8080/api/v1/rooms \
     -H "Content-Type: application/json" \
     -d "{\"id\":\"LIB-301\",\"name\":\"Library Quiet Study\",\"capacity\":50}"
```

**3. List all rooms**
```bash
curl http://localhost:8080/api/v1/rooms
```

**4. Register a sensor inside the room**
```bash
curl -X POST http://localhost:8080/api/v1/sensors \
     -H "Content-Type: application/json" \
     -d "{\"id\":\"CO2-001\",\"type\":\"CO2\",\"status\":\"ACTIVE\",\"currentValue\":0,\"roomId\":\"LIB-301\"}"
```

**5. Filter sensors by type**
```bash
curl "http://localhost:8080/api/v1/sensors?type=CO2"
```

**6. Append a reading to that sensor (sub-resource)**
```bash
curl -X POST http://localhost:8080/api/v1/sensors/CO2-001/readings \
     -H "Content-Type: application/json" \
     -d "{\"value\":612.4}"
```

**7. Read the historical log**
```bash
curl http://localhost:8080/api/v1/sensors/CO2-001/readings
```

**8. Try to delete a non-empty room (expect 409 Conflict)**
```bash
curl -i -X DELETE http://localhost:8080/api/v1/rooms/LIB-301
```

**9. Try to register a sensor with an unknown room (expect 422)**
```bash
curl -i -X POST http://localhost:8080/api/v1/sensors \
     -H "Content-Type: application/json" \
     -d "{\"id\":\"TEMP-X\",\"type\":\"Temperature\",\"status\":\"ACTIVE\",\"currentValue\":0,\"roomId\":\"NO-SUCH\"}"
```

---

## Conceptual Report

> Per the coursework brief, this section contains the answers to the
> questions posed in each part of the specification.

### Part 1 — Service Architecture & Setup

**Q1.1 — Default lifecycle of a JAX-RS resource class. Singleton or per-request?**

By default a JAX-RS runtime such as Jersey treats every resource class as a
**per-request** component. When an HTTP request hits a route, the container
creates a brand-new instance of the matching resource class, invokes the
method, and then throws the instance away as soon as the response has been
written. Field state held on the resource therefore lives for the duration
of *one* request only.

This has a direct consequence for in-memory storage: if I were to keep a
`HashMap<String, Room>` as a field on `RoomsEndpoint`, that map would be
re-initialised on every single call and the API would behave as if no data
was ever saved. To work around this I introduced **dedicated repository
classes** (`RoomRepository`, `SensorRepository`, `ReadingRepository`), each
exposed as an eager singleton through a `private static final INSTANCE`
field plus a `get()` accessor. Resource classes obtain a reference to the
repository in their constructor; the data therefore lives at process scope
and survives as many requests as Jetty is happy to handle.

Because Jetty processes requests on multiple worker threads, two clients
could legitimately be hitting the same endpoint simultaneously. Plain
`HashMap` is not safe for that, so the repositories are backed by
`ConcurrentHashMap`, with `CopyOnWriteArrayList` for the per-sensor reading
log. That gives me lock-free reads, atomic puts/removes, and removes any
need for hand-rolled `synchronized` blocks &mdash; which is the kind of
defect that quickly causes data loss or race conditions in concurrent
in-memory APIs.

**Q1.2 — Why does HATEOAS matter compared to static documentation?**

HATEOAS (Hypermedia As The Engine Of Application State) is the principle
that responses should *carry the next moves a client can make* rather than
forcing the client to memorise URLs from a separate document. My
`DiscoveryEndpoint` returns a `_links` block with relations like `rooms` and
`sensors`, so a client only needs to know one URL &mdash; the API root.

The benefits over static documentation are practical:

- **Decoupling.** If the team renames `/api/v1/rooms` to `/api/v1/spaces`
  tomorrow, every client that follows the discovery link continues to work,
  while clients reading hard-coded URLs from a PDF break instantly.
- **Discoverability.** New developers can `curl` the root and immediately
  see what the API offers; they do not need to hunt down a wiki page that
  may already be out of date.
- **State transitions.** Hypermedia can carry contextual links (for
  example, a room response can advertise its own delete URL only when the
  room is actually deletable), giving clients runtime hints about which
  actions are currently legal.
- **Versioning resilience.** Upgrades to the API can ship new links
  alongside the old ones, letting clients adopt them at their own pace.

In short, HATEOAS turns the API itself into the source of truth, and that
is far more robust than any static documentation artefact.

### Part 2 — Room Management

**Q2.1 — Returning IDs only versus full room objects.**

Returning **only IDs** keeps the payload tiny and the response cheap to
serialise, but it forces the client into the classic *N+1 problem*: after
one call to `GET /rooms` it has to fire off one extra request per room to
fetch the rest of the data. With 500 rooms that is 501 round trips, which
on a typical RTT will easily dominate any bandwidth savings the small
payload gave you. It also adds a lot of code on the client because every
caller has to orchestrate that fan-out.

Returning **full Room objects** doubles the payload size in absolute terms
(an extra few hundred bytes per room) but cuts the request count to one,
which is the right trade-off when each object is small. The Room model is
small enough &mdash; id, name, capacity and a list of sensor ids &mdash;
that I went with the full-object approach. If the collection ever grew
into the tens of thousands I would introduce pagination
(`?page=…&size=…`) and optionally a `?fields=` projection so clients can
request exactly the columns they need.

**Q2.2 — Is the `DELETE` operation idempotent?**

Yes. Idempotency is defined in RFC 7231 §4.2.2 as a property of the
*server-side effect*, not of the response status. The first
`DELETE /api/v1/rooms/LIB-301` removes the room and returns `204 No
Content`. Any subsequent `DELETE` with the same URL produces a `404 Not
Found` because the room is no longer there, but the **state of the system
is exactly the same**: there is no room with id `LIB-301`. Sending the
request once or a hundred times leaves the server in the same condition,
which is what idempotency requires.

The 409-on-non-empty case does not break this either: an attempted delete
that is rejected because of attached sensors does not change state at all,
so retrying it as many times as you like produces the same outcome.

### Part 3 — Sensor Operations & Linking

**Q3.1 — What happens if a client sends `text/plain` or `application/xml`
when the resource declares `@Consumes(APPLICATION_JSON)`?**

`@Consumes` is part of the **content negotiation** the JAX-RS runtime does
*before* it ever calls my method. When a request arrives with a
`Content-Type` header that is not in the consumed list, Jersey rejects the
request with HTTP `415 Unsupported Media Type` and my resource code never
runs. This is a clean failure mode: it never reaches the business logic,
so there is no risk of half-deserialised state, partial writes or
mysterious crashes inside the JSON parser.

The advantage is twofold. First, it removes a whole class of defensive
code from inside the resource (no need to inspect the headers manually).
Second, it gives clients an unambiguous, machine-readable answer
(`415`) instead of a confusing 400 / 500 that depends on how far the body
got through Jackson before something blew up.

**Q3.2 — Why is `@QueryParam` better than baking the filter into the URL
path?**

URL path segments are meant to identify *resources*; a sensor of type CO2
is not a different resource from a sensor of type Temperature, they are
both members of the same `/sensors` collection. Putting the filter in the
path (`/sensors/type/CO2`) overloads the URL with what is really a search
criterion, and that creates several real problems:

- **No optionality.** With a query parameter you simply omit `?type=…` to
  get the unfiltered collection. With a path segment you would need a
  separate route just for the unfiltered case.
- **No composition.** Multiple filters compose trivially in the query
  string (`?type=CO2&status=ACTIVE`) but become awkward in the path
  (`/sensors/type/CO2/status/ACTIVE`), and the order suddenly becomes
  significant.
- **Caching semantics.** Proxies and CDNs already understand that the
  query string changes the cached representation of the same resource;
  baking the filter into the path produces a *new* resource URI that
  fragments the cache.
- **REST consistency.** Using query parameters for filtering, sorting and
  pagination is a widely understood convention &mdash; clients,
  documentation tools, and frameworks all expect it.

For those reasons I implemented the type filter on `GET /sensors` with
`@QueryParam("type")`.

### Part 4 — Sub-Resources

**Q4.1 — Architectural benefits of the Sub-Resource Locator pattern.**

In `SensorsEndpoint` the method annotated with
`@Path("/{sensorId}/readings")` does **not** carry a `@GET` or `@POST`
annotation. Instead, it returns a fresh `ReadingsSubResource` instance,
and JAX-RS continues dispatching the request against that returned object.
This locator pattern brings several real benefits to a non-trivial API:

- **Single Responsibility.** `SensorsEndpoint` only deals with sensor CRUD;
  `ReadingsSubResource` only deals with the reading log. Each class stays
  small, focused and easy to test in isolation. Without the pattern,
  every nested path
  (`/sensors/{id}/readings/{rid}`, `/sensors/{id}/readings/aggregate`, ...)
  would have to live inside one ever-growing controller.
- **Pre-flight validation.** The locator method is a natural place to
  verify that the parent sensor exists. If it does not, I throw a
  `NotFoundException` *once* and the entire `/readings` sub-tree is short
  circuited &mdash; the sub-resource itself never has to repeat that
  check.
- **Context propagation.** I can inject the sensor id into the
  sub-resource's constructor so it never has to re-parse it from the URI;
  the sub-resource just knows which sensor it is operating on.
- **Independent evolution.** Adding a new operation to the reading log
  (say, `DELETE` to wipe history, or a sub-resource for daily averages)
  is a change to one focused class; it does not pollute the sensor
  controller at all.

In short, sub-resource locators are how JAX-RS supports *delegation by
URI*, and they keep large APIs maintainable as the number of nested paths
grows.

### Part 5 — Error Handling, Exception Mapping & Logging

**Q5.2 — Why is HTTP 422 more accurate than 404 for a missing reference
inside a JSON body?**

`404 Not Found` is reserved for the case where the **request URI itself**
does not resolve to a resource. When a client `POST`s a sensor whose JSON
body contains a `roomId` that does not exist, the URI
(`/api/v1/sensors`) is perfectly valid &mdash; what is broken is a
*reference inside the payload*. Returning 404 in that situation would
mislead the developer into thinking they used the wrong endpoint and would
send them down the wrong debugging path entirely.

`422 Unprocessable Entity` (RFC 4918) is exactly the right status here:
the server understood the content type, parsed the JSON successfully, the
syntax was fine, but the **semantics** were wrong. That is precisely the
"valid format, invalid data" niche that 422 was created to fill. The
message body my mapper returns explains *which* reference was bad, so the
client immediately knows to fix the `roomId` rather than the URL.

**Q5.4 — Security risks of exposing internal Java stack traces.**

Stack traces are wonderful for developers and dangerous in production
because they leak structural information that an attacker can mine:

- **Framework and version fingerprinting.** Frames such as
  `org.glassfish.jersey.server.…` advertise the exact framework and often
  the version, which the attacker can immediately cross-reference against
  CVE databases for known exploits.
- **Internal package layout.** Names like
  `uk.ac.westminster.campus.repo.RoomRepository.findById` tell an attacker
  how the codebase is organised, including which classes deal with
  authentication, persistence or payment.
- **File paths and line numbers.** They reveal the deployment layout and
  even the build configuration (e.g. shaded JARs, custom class loaders).
- **Sensitive payloads.** Some exceptions echo the offending input back
  inside the message; a SQL exception might leak a partial query, an
  IO exception might leak an internal file system path.
- **Behavioural probing.** Attackers can deliberately trigger different
  errors to see how the application reacts, gradually mapping out
  internal logic and validation rules.

To eliminate that exposure, the project ships a
`FallbackThrowableMapper` that catches any unhandled `Throwable`, logs the
stack trace **server-side**, and returns a flat
`{ "status": 500, "error": "Internal Server Error", "message": "..." }`
response with no implementation detail at all. The dev team still gets
the full diagnostic in the logs; the outside world never sees it.

**Q5.5 — Why use JAX-RS filters for cross-cutting concerns instead of
manual `Logger.info()` calls inside every method?**

Logging, authentication, request-id propagation and metrics are textbook
*cross-cutting concerns*: they apply uniformly to every endpoint and have
nothing to do with the business logic of any one of them. Sprinkling
`Logger.info()` calls into every resource method has three serious
downsides:

- **Duplication and drift.** The same five lines copy-pasted into thirty
  methods inevitably drift over time &mdash; one method logs the URI,
  another logs the method, a third forgets to log the response. Logs
  become inconsistent and unreliable.
- **Maintenance cost.** Changing the log format means editing every
  resource method instead of one filter; adding a new field (say, an
  `X-Request-Id`) becomes a project-wide refactor.
- **Coupling.** The resource class is now responsible for two unrelated
  things (handling the request *and* observability), which violates
  Single Responsibility and makes unit tests harder to write.

The `AccessLogFilter` in this project implements both
`ContainerRequestFilter` and `ContainerResponseFilter`, so it is invoked
for every inbound request and every outbound response without the
resources knowing anything about it. The format lives in exactly one
place. New endpoints get logging for free. If we ever want to disable
logging for, say, health-check probes, that is a single `if` inside the
filter rather than a sweeping change across the codebase. That is
precisely the value proposition of filters in JAX-RS.
#   C A M P U S - R E S T - A P I  
 
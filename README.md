# Elevator Simulation (Java Threads)

A multithreaded elevator simulation for CMSC 125. Four elevators serve a 50-floor building, and each elevator runs on its own thread.

## Specs

| Setting | Value |
|---|---|
| Elevators | 4 |
| Floors | 1 to 50 |
| Capacity | 10 people per elevator |
| Travel time | 500 ms per floor |
| Doors open | 1000 ms |

All values are in `Config.java`.

**Input modes**
1. **CSV file:** requests are released at their `time` (see `data/sample_basic.csv`).
2. **Real-time:** type `from to` in the console (e.g. `5 32`), plus `status`, `help` and `quit`.
3. **GUI:** call elevators, load a CSV, add random traffic, take elevators out of service, pause, and stop.

## How to run

```
javac -d out src/elevatorsim/*.java
java -cp out elevatorsim.Main
```

Run from the project folder so `data/` and `logs/` are found. Every run is also logged to `logs/sim-log.txt`.

## Threads

| Thread | What it does |
|---|---|
| `main` | Shows the menu and starts the chosen mode |
| `Elevator-1` to `Elevator-4` | Moves its elevator floor by floor, opens doors, picks up and drops off |
| `Dispatcher` | Takes each request from the queue and gives it to the best elevator |
| `CsvFeeder` | Adds CSV requests to the queue at their scheduled time |
| `ConsoleInput` | Reads typed requests in real-time mode |
| `StatusPrinter` | Prints a status table every 5 s in CSV mode (daemon) |
| `RandomTraffic` | Adds a random passenger every 1.5 s (GUI) |
| `Stopper` | Stops the simulation without freezing the window (GUI) |
| Swing EDT | Draws the window and handles buttons (GUI) |

## Locks and synchronization

| Where | Why |
|---|---|
| `RequestQueue` (`synchronized`, `wait` / `notifyAll`) | Shared producer-consumer queue. Input threads add, the dispatcher takes and waits while it's empty |
| `Elevator` (each elevator is its own lock) | The dispatcher adds stops while the elevator thread moves. Sleeping happens outside the lock |
| `SimLogger` (`static synchronized`) | Lines from different threads never mix |
| `Request.nextId()` (`synchronized`) | No duplicate passenger IDs |
| `PauseGate` (`wait` / `notifyAll`) | Pauses and resumes the elevators and random traffic |
| `volatile` flags, `interrupt()`, `join()` | Stop threads cleanly and wait for them to finish |

**Deadlock avoidance:** the dispatcher never holds the queue lock while calling an elevator. An elevator may add a request back to the queue while holding its own lock, so locks are only ever taken in the order elevator, then queue.

## Authors

Gab and Carla

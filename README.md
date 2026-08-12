# Ground Focus Items

A [RuneLite](https://runelite.net/) plugin for Old School RuneScape that ranks the up to
3 item meshes in each ground pile by value, then lets you show, hide, resize, or isolate
them individually.

## Features

- **Ranking** — every pile slot is ranked by value (item #1 = most valuable, #2, #3),
  judged by Grand Exchange price or High Alchemy value.
- **Filtering and scaling** — show/hide each ranked item independently and render it at
  its own size (10%–1000%). Also supports a name list of items to always hide completely,
  and a minimum value below which any item is hidden regardless of rank.
- **Focus item** — define a value threshold (or a name list) that marks an item as the
  pile's "focus item", and optionally render it alone with everything else in that pile
  hidden, scaled to its own configurable size.

## Building / running locally

```
./gradlew runClient
```

This launches a real RuneLite client with the plugin built in, for local testing.

## License

BSD 2-Clause — see [LICENSE](LICENSE).

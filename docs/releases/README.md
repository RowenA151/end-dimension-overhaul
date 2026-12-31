# Releases

Each file here is the text of one release: `zipN.md`, with `commit: <full hash>` on its first line, then a blank line, then Markdown. Anyone can read it on the [Releases page](https://github.com/RowenA151/end-dimension-overhaul/releases), so write it for players and leave out names and other private things.

1. Add `zipN.md` for a commit on main whose world checks passed (`smoke.yml`, plain and with C2ME).
2. Once it is on main, [run the Release workflow](https://github.com/RowenA151/end-dimension-overhaul/actions/workflows/release.yml) with **Publish** ticked. It builds and publishes every zip here that has no release yet. Without the tick it only builds them.

The highest number is marked as the latest, so <https://github.com/RowenA151/end-dimension-overhaul/releases/latest> always leads to the newest zip.

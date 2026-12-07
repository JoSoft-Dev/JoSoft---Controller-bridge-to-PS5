# Third-party source checkout

Run `scripts/get-chiaki-ng.sh` to fetch the upstream chiaki-ng `v1.10.1` source into this
folder. It is intentionally not vendored in this archive.

The current JSOFT Android app does **not** yet link the upstream native library or call its
Android session API. Fetching the source is a reproducible preparation step, not a claim that
the JNI integration is complete. Review upstream `COPYING`, `LICENSES/`, and all dependency
licenses before redistribution.

# License inventory

## JoSOFT-authored material

A draft JoSOFT non-commercial licence is provided in
[`../LICENSE-JOSOFT.md`](../LICENSE-JOSOFT.md). It applies only to
JoSOFT-authored files/components that are expressly marked as covered by
`LicenseRef-JoSOFT-NonCommercial` and that are legally independent of
AGPL-covered works.

No file-level coverage list has yet been established. Do not assume that
all app code, the Android application as a whole, or code linked/combined
with Chiaki-ng is covered by the JoSOFT non-commercial terms. The root
`LICENSE` remains AGPL-3.0. The draft does not override AGPL permissions.

## Third-party material

Chiaki-ng v1.10.1 and the supplied submodule working trees are vendored under
`third_party/chiaki-ng/`. Preserve its `COPYING`, `LICENSES/`, source
copyright notices, and third-party dependency notices. This directory also
includes the upstream Android JNI and Kotlin facade used by JSOFT.

Generate and ship a complete third-party license inventory/SBOM for every
release. Review all individual dependency licences before binary
redistribution. AGPL source and network-interaction obligations may apply
to the combined work. Obtain qualified legal advice before asserting that
any portion of the combined app can be distributed under separate
non-commercial terms.

Upstream: https://github.com/chiaki-ng/chiaki-ng

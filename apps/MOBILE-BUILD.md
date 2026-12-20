# Mobile apps — build & publish (iPhone + Android)

Both apps (**customer** and **delivery**) are Flutter, so one codebase builds **both iPhone and Android**.
You do **not** need to own a Mac — we build in the cloud with **Codemagic** (free macOS build minutes).

Bundle IDs (set by the build): `in.saharabazaar.saharaCustomerApp`, `in.saharabazaar.saharaDeliveryApp`.

---

## What you need

| To publish on | Account | Cost | Mac needed? |
|---|---|---|---|
| **Google Play** (Android) | Google Play Developer | **$25 once** | No |
| **Apple App Store** (iPhone) | Apple Developer Program | **$99/year** | No (Codemagic uses its Macs) |

The apps also need the **backend live** (your VPS). Each app has a Settings screen to point at `https://api.saharabazaar.co.in` and pick the store/branch.

---

## Build in the cloud (Codemagic) — no Mac

1. Create a free account at **codemagic.io** and connect this Git repository.
2. Codemagic reads **`codemagic.yaml`** (repo root) and shows 4 workflows:
   - *Customer App — Android*, *Customer App — iPhone (iOS)*
   - *Delivery App — Android*, *Delivery App — iPhone (iOS)*
3. **Android:** run the Android workflow → download the APK/AAB → upload to Google Play.
4. **iPhone (test build, no Apple account):** run the iOS workflow as-is — it builds with `--no-codesign` and **proves the app compiles for iPhone**.
5. **iPhone (publish):** once you have the **Apple Developer account**:
   - In App Store Connect, create an **API key**; add it to Codemagic as a credentials group.
   - In each iOS workflow, enable `ios_signing` (bundle IDs above) and change the build step to `flutter build ipa --release`.
   - Add a publishing step to send the build to **TestFlight / App Store**.
   - (I can fill all of this in for you once the Apple account exists.)

---

## Status
- ✅ Apps are **iPhone- and Android-build-ready** (brand theme applied; cloud pipeline in `codemagic.yaml`).
- ⏳ **Apple Developer account** ($99/yr) is the one remaining requirement to publish to iPhone.
- ⏳ Full professional screen-by-screen design on mobile + final app icons: next pass.
- ⏳ Point the apps at the backend once the **VPS** is live.

# Sahara Bazaar — Customer app (Flutter)

Browse the catalogue, place an order (which reserves stock), and track its status —
all against the ERP API (`/api/v1`, Blueprint §4.17).

## Build (needs the Flutter SDK, not present in the build workspace)
```
cd apps/customer-app
flutter create .          # generate android/ios/web platform folders
flutter pub get
flutter run               # or: flutter build apk
```

## Configure
Open the ⚙ (Settings) from the app bar and set:
- **API base URL** — e.g. `http://10.0.2.2:8080/api/v1` (Android emulator → host) or your staging URL.
- **Bearer token** — a customer OAuth2 token (production: the login flow).
- **Store id** — the fulfilling store UUID.

## Structure
- `lib/session.dart` — base URL, token, store id (in-memory).
- `lib/api.dart` — REST client (products, create/get order).
- `lib/models.dart` — Product, Order.
- `lib/screens/` — catalogue, cart, track.

# Sahara Bazaar — Delivery app (Flutter)

Riders see their assigned deliveries and advance each one
(PICKED_UP → EN_ROUTE → DELIVERED) against the ERP API (`/api/v1/deliveries`, §4.17).

## Build (needs the Flutter SDK, not present in the build workspace)
```
cd apps/delivery-app
flutter create .
flutter pub get
flutter run
```

## Configure
From ⚙ Settings set the **API base URL** and the rider's **bearer token**.
The list uses `?mine=true`, so it shows deliveries assigned to the token's rider.

## Structure
- `lib/session.dart` — base URL + token.
- `lib/api.dart` — list my deliveries, update status.
- `lib/models.dart` — Delivery.
- `lib/screens/deliveries_screen.dart` — assignments + status actions.

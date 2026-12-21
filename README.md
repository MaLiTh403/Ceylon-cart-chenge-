# AUREX MARKET — Android Multi-Vendor Marketplace

**Tagline:** Shop Everything. Discover More.  
**Market:** Sri Lanka (Currency: LKR / `Rs.`)  
**Stack:** Native Android (Kotlin, Jetpack Compose, Material 3), Firebase Firestore & Auth (Google Sign-In via Credential Manager).

## Architecture
- `data/model/`: Firestore `@Keep @IgnoreExtraProperties` models, 25 Sri Lankan districts, LKR formatter, phone validation, and `SampleCatalog` (11 categories, 5 sellers, 32 products, 12 reviews, 5 coupons).
- `data/repository/`: `AuthHelper` (Credential Manager), `MarketplaceRepository`, `SellerAndAdminRepository`.
- `data/firebase/`: Structured JSON `handleFirestoreError()` logger.
- `ui/theme/`: Deep Black (`#111111`), Pure White (`#FFFFFF`), Premium Gold (`#D4AF37`), Light Grey (`#F7F7F7`), Dark Mode, bundled `Poppins` & `Inter` fonts.
- `ui/screens/`: Splash, 3-page Onboarding, Google Sign-In, Home, Categories, Search & Filters, Product Details, Cart, Wishlist, 4-step Checkout with DEMO Payment Simulator, Orders & Tracking, Notifications, Account/Profile, Seller Hub, and Admin Control Center.
- `firebase-blueprint.json`, `firestore.rules`, `firebase.json`, `firestore.test.js`: Complete zero-trust schema, RBAC rules, and emulator unit tests.

## Demo & Security Notes
- Authentication uses **Google Sign-In** (Firebase Auth) — anonymous and password fallbacks are intentionally disabled.
- All checkout transactions are clearly labeled **DEMO**; no real card numbers, CVVs, or financial credentials are collected or processed.
- Open **Account → Admin Control Center** (with the configured admin Google account) and tap **Seed Demo Marketplace Data** to populate Cloud Firestore with the 11 categories, 5 demo sellers, 32 products, 5 coupons, and 12 reviews.
- Sinhala-ready localization resources are included in `app/src/main/res/values-si/strings.xml`.

## Build & Rules Test Commands
```bash
# Compile Android debug build
./gradlew :app:assembleDebug

# Run Firestore rules tests (requires Node + Firebase CLI)
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```

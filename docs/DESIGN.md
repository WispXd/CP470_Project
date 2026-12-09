# FridgeChef: Design Notes (CP470 Group 4: Ethan Liu, Max Shu)

Scan your fridge, get recipes that use what you have, and cook hands-free with voice guidance.

## 1. User stories → tasks

| # | User story | Tasks (status) |
|---|-----------|----------------|
| US1 | As a home cook, I want to photograph my fridge so the app finds my ingredients. | Camera/gallery capture ✅ · ML Kit on-device labelling ✅ · user confirms chips ✅ · custom food model ⏳ |
| US2 | As a user, I want to fix the ingredient list by hand. | Pantry list, add/remove/undo/clear ✅ · ingredient details + rename ✅ |
| US10 | As a user, I want to look back at what I scanned. | Scan history list ✅ · scan details + add all ✅ · delete / clear ✅ |
| US3 | As a budget-conscious user, I want recipes ranked by what I already have. | Match score + missing list ✅ · "Ready to cook" filter ✅ |
| US4 | As a user with dietary needs, I want to filter recipes. | Vegetarian / gluten-free / halal-friendly ✅ · cuisine / difficulty / time ✅ · allergy list ⏳ |
| US5 | As a beginner, I want step-by-step guidance read aloud. | Cooking mode + TTS ✅ · step timers ✅ · swipe/pinch gestures ✅ |
| US6 | As a cook with messy hands, I want voice control. | "next/back/repeat/timer/stop" ✅ · continuous wake-word listening ⏳ |
| US7 | As a user, I want to save my own recipes and favourites. | Add-recipe form ✅ · favourites ✅ · delete own recipes ✅ |
| US8 | As a user, I want to share thoughts after cooking. | Rating + comment reviews ✅ · share recipe + shopping list ✅ |
| US9 | As a user, I want my own account so the app knows who I am. | Sign up / sign in / sign out ✅ · edit profile ✅ · demo account ✅ · per-user pantry and favourites ⏳ · server accounts ⏳ |

## 2. Main use case: "Cook from my fridge"

1. User taps **Scan my fridge**, then takes or picks a photo.
2. The system labels the image on-device and shows suggested ingredients (known ones pre-ticked).
3. User confirms, and the ingredients are stored in the pantry.
4. User opens **Find recipes**; the system ranks recipes by match percentage and applies filters.
5. User opens a recipe, sees have/missing ingredients and taps **Start cooking**.
6. The system reads each step aloud; the user swipes or speaks to move on and starts timers.
7. On the final step the system asks for a rating/comment and saves the review.

*Alternatives:* 2a no camera → gallery or manual entry; 2b nothing recognised → manual entry; 6a speech recogniser unavailable → buttons/gestures.

## 3. Architecture

```mermaid
flowchart TB
  subgraph UI["UI layer (Activities + XML)"]
    Login[LoginActivity] --> Register[RegisterActivity]
    Login --> Main
    Main --> Profile[ProfileActivity]
    Main[MainActivity] --> Scan[ScanActivity]
    Scan --> History[ScanHistoryActivity + ScanDetailFragment]
    Pantry --> PItem[PantryItemActivity + PantryItemFragment]
    Main --> Pantry[PantryActivity]
    Main --> List[RecipeListActivity]
    List --> Detail[RecipeDetailActivity + RecipeDetailFragment]
    Detail --> Cook[CookingModeActivity]
    List --> Add[AddRecipeActivity]
  end
  subgraph Logic["Domain logic (pure Java, unit tested)"]
    Matcher[RecipeMatcher] --- Filter[RecipeFilter]
    Ing[Ingredients]
    Voice[VoiceCommandParser]
    Timer[StepTimerParser]
  end
  subgraph Services["Device services"]
    MLKit[(ML Kit Image Labeling)]
    TTS[(TextToSpeech)]
    STT[(Speech recogniser)]
    Cam[(Camera app / Photo picker)]
  end
  subgraph Data["Data layer"]
    US[UserStore] --> Prefs[(SharedPreferences: accounts + session)]
    PR[PantryRepository] --> DB[(SQLite: DatabaseHelper)]
    RR[RecipeRepository] --> DB
    SH[ScanHistoryRepository] --> DB
  end
  Scan --> MLKit & Cam
  Cook --> TTS & STT
  UI --> Logic
  UI --> PR & RR & US & SH
```

## 4. Classes

| Package | Class | Responsibility |
|---|---|---|
| `model` | `Recipe` (+Builder), `Difficulty`, `PantryItem`, `Review`, `RecipeMatch`, `User`, `ScanRecord` | Plain data objects |
| `logic` | `Ingredients` | Normalise names (case, plurals), staples, list parsing |
| | `RecipeMatcher` | Have/missing per recipe, ranking |
| | `RecipeFilter` | Cuisine, difficulty, time, diet, favourites, ready-to-cook |
| | `VoiceCommandParser`, `StepTimerParser` | Speech → command; "20 minutes" → timer |
| | `PantryUsage` | Which recipes use a pantry ingredient |
| | `LabelTextMatcher` | Ingredients named in package text, incl. French labels and common brands |
| | `AccountValidator`, `PasswordHasher` | Username/password/email rules; salted SHA-256 password hashes |
| `data` | `DatabaseHelper`, `SeedData` | Schema (6 tables, cascading FKs; version 2 adds `scans`), 12 starter recipes |
| | `PantryRepository`, `RecipeRepository`, `ScanHistoryRepository` | CRUD, rename, favourites, reviews, scan history |
| `auth` | `LoginActivity`, `RegisterActivity`, `ProfileActivity`, `UserStore`, `AuthMessages` | Sign in/up/out, profile; accounts kept in SharedPreferences (no database yet) |
| `scan` | `ScanActivity`, `IngredientDetector`, `ImageUtils` | Capture → downsample → label the image and read the package text (ML Kit, on device) → confirm; saves each scan (AsyncTask) |
| | `ScanHistoryActivity`, `ScanHistoryAdapter`, `ScanDetailFragment`, `ScanFormatter` | Past scans: ListView (AsyncTask), details fragment, custom clear dialog |
| `pantry` | `PantryActivity`, `PantryAdapter` | Pantry ListView (AsyncTask), add/remove/clear |
| | `PantryItemActivity`, `PantryItemFragment`, `RenameIngredientDialog` | Ingredient details, recipes using it, custom rename dialog |
| `recipes` | `RecipeListActivity`, `RecipeAdapter`, `RecipeDetailActivity`, `RecipeDetailFragment`, `AddRecipeActivity`, `ReviewDialog`, `RecipeFormatter` | Browse (ListView, AsyncTask), view (fragment; side by side on tablets), create, review |
| `cooking` | `CookingModeActivity`, `CookingVoiceGuide`, `SwipeGestureListener`, `PinchTextZoomListener` | Hands-free cooking (gestures adapted from course samples) |

```mermaid
classDiagram
  class Recipe { -long id; -String name; -String cuisine; -Difficulty difficulty; -int cookTimeMinutes; -boolean vegetarian, glutenFree, halal, favourite, userCreated; -List~String~ ingredients; -List~String~ steps }
  class RecipeMatch { +getHave() List; +getMissing() List; +getScore() double; +canMakeNow() boolean }
  class RecipeMatcher { +hasIngredient(String) boolean; +match(Recipe) RecipeMatch; +rank(List, RecipeFilter) List }
  class RecipeFilter { +accepts(Recipe) boolean }
  class PantryItem { -long id; -String name; -long addedAt }
  class Review { -long id; -long recipeId; -int rating; -String comment; -long createdAt }
  class RecipeRepository { +getAll(); +getById(); +insert(); +setFavourite(); +getReviews(); +addReview() }
  class PantryRepository { +getAll(); +getNames(); +add(); +addAll(); +delete(); +clear() }
  class IngredientDetector { +detect(Bitmap, Callback) }
  class CookingVoiceGuide { +speak(String); +stop(); +setMuted(boolean) }
  Recipe --> Difficulty
  RecipeMatch --> Recipe
  RecipeMatcher ..> RecipeMatch : creates
  RecipeMatcher ..> RecipeFilter : uses
  Review --> Recipe : recipeId
  RecipeRepository ..> Recipe
  RecipeRepository ..> Review
  PantryRepository ..> PantryItem
  CookingModeActivity --> CookingVoiceGuide
  CookingModeActivity --> SwipeGestureListener
  CookingModeActivity --> PinchTextZoomListener
  ScanActivity --> IngredientDetector
```

## 5. Cooking-mode states

```mermaid
stateDiagram-v2
  [*] --> ShowingStep: open recipe
  ShowingStep --> ShowingStep: next / back (button, swipe, voice)
  ShowingStep --> Listening: mic button
  Listening --> ShowingStep: command parsed
  ShowingStep --> TimerRunning: start timer
  TimerRunning --> ShowingStep: finished / cancelled (keeps running across steps)
  ShowingStep --> Reviewing: next on last step
  Reviewing --> [*]: save / skip
```

## 6. Accounts (demonstration version)

* `LoginActivity` is the launcher. If someone is already signed in it opens `MainActivity` straight away.
* `UserStore` saves each account in SharedPreferences as JSON (username, name, email, salt, password hash) plus a `current_user` key for the session. Passwords are never stored in plain text.
* A demo account (`demo` / `demo1234`) is created on first launch for presentations.
* Limits: accounts exist only on this device, and the pantry, favourites and reviews are still shared by everyone using the device. Moving accounts to SQLite or a server only means changing `UserStore`.

## 7. Lists, background work and fragments

* All three sections show their items in a **ListView** with a `BaseAdapter` (`RecipeAdapter`, `PantryAdapter`, `ScanHistoryAdapter`). Rows reuse views through a ViewHolder.
* Each section reads the database with an **AsyncTask** while a progress bar shows: `LoadRecipesTask`, `LoadPantryTask`, `LoadHistoryTask`, plus `SaveScanTask` for saving scans. They are static nested classes holding a `WeakReference` to the activity, so rotating or leaving the screen can't leak it. AsyncTask is deprecated from Android 11 but is required by the course; the modern replacement is an `Executor` plus a main-thread `Handler`.
* Each section's details are a **fragment**: `RecipeDetailFragment` (on its own screen on phones, beside the list on tablets via `layout-sw600dp`), `PantryItemFragment`, and `ScanDetailFragment` (on top of the history list, closed with Back).
* Custom dialogs (own layouts): `ReviewDialog` (recipes), `RenameIngredientDialog` (pantry), the clear-history dialog (scan).

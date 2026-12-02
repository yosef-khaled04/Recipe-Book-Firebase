\# Recipe Book 🍲



!\[Android CI/CD](https://github.com/yosef-khaled04/Recipe-Book-Firebase/actions/workflows/android-ci.yml/badge.svg)



An Android app for sharing recipes — users can sign up, add recipes with images, and browse recipes from others.



\*\*Tech:\*\* Java / Kotlin · Firebase Auth \& Firestore · Supabase Storage · Glide · OkHttp



\---



\## ⚙️ CI/CD Pipeline



Every push and pull request to `main` runs an automated pipeline with \*\*GitHub Actions\*\*

(`.github/workflows/android-ci.yml`):



```

lint  ──►  test (JDK 17 + JDK 21)  ──►  build  ──►  release

```



| Job | What it does |

|---|---|

| \*\*Lint\*\* | Checks code quality with `./gradlew lintDebug` and uploads the lint report |

| \*\*Unit tests\*\* | Runs JUnit tests with `./gradlew testDebugUnitTest` on \*\*JDK 17 and 21\*\* (matrix) |

| \*\*Build APK\*\* | Builds the debug APK with `./gradlew assembleDebug` and uploads it as an artifact |

| \*\*Publish release\*\* | Creates a GitHub Release with the APK — \*\*only on push to `main`\*\* |



\*\*Features used:\*\*

\- `needs` — jobs run in order; if one fails, the next ones stop.

\- `matrix` — unit tests run on two Java versions in parallel.

\- `secrets` — no keys are stored in the code.

\- `if` — the release runs only for pushes to `main`, not for pull requests.

\- `cache: gradle` — Gradle dependencies are cached to speed up builds.

\- `workflow\_dispatch` — the pipeline can be started manually from the Actions tab.



\## 🔐 Secrets



| Secret | Purpose |

|---|---|

| `GOOGLE\_SERVICES\_JSON` | The Firebase config file (`app/google-services.json`) encoded in Base64. The workflow decodes it before building. |



To add it: \*\*Settings → Secrets and variables → Actions → New repository secret\*\*.

To create the value on your machine:



```bash

base64 -w 0 app/google-services.json

```



`app/google-services.json` is listed in `.gitignore`, so it is never committed.



\## 📥 Download



Get the latest APK from the \[Releases](https://github.com/yosef-khaled04/Recipe-Book-Firebase/releases) page.


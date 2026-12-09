# Android Challenge

Fork this repo and work on your own github.

## Tech used
- **Language / UI:** Java 17, XML layouts, Material 3, AppCompat, ConstraintLayout
- **Networking:** gRPC (lite, OkHttp transport) with Protocol Buffers, compiled by the protobuf Gradle plugin
- **Jetpack:** Lifecycle ViewModel and LiveData
- **Build:** Gradle 8.14.5, Android Gradle Plugin 8.12.3, Kotlin plugin 2.2.0
- **SDK:** compileSdk 36, targetSdk 35, minSdk 33
- **Test:** JUnit 4, AndroidX Test, gRPC in-process transport
- **Server (provided):** Java gRPC server in `server/`

## Task
The app should call the `Greeter.SayHello` gRPC service (`app/src/main/proto/hello.proto`) and show the
greeting it returns on screen.

## Expectations
- Use MVVM and modern Android best practices.
- Handle the cases a real user would hit.
- Write the tests you think are necessary.

## Run
1. Use JDK 17-21 for Gradle (Gradle 8.14.5 does not support JDK 25+).
2. Start the server: `./gradlew :server:run` (plaintext, port 50051).
3. Run the `app` on an emulator. It reaches the host at `10.0.2.2:50051`.
4. On a physical device on the same Wi-Fi, build with your computer's LAN IP instead:
   `./gradlew :app:installDebug -PgreeterHost=192.168.1.20`

## Live session: getting the server update
If you forked this repo before the live session, your fork won't have the newer branch. Pull it from the original repo:

```
git remote add upstream https://github.com/Mereb-Tech/android_challenge.git
git fetch upstream live-message-id
git checkout -b live-message-id upstream/live-message-id
```

To apply only the server change on top of your own work, cherry-pick it instead:

```
git cherry-pick baab716
```

## Solution notes

### Architecture
```
MainActivity ──observes──> MainViewModel ──> GreeterRepository (interface)
renders GreetingUiState    LiveData state      └─ GrpcGreeterRepository
                                                  gRPC call on a background thread
```
- `data/` is the only package that knows the app talks gRPC: it builds the channel, makes the call
  with a 5 s deadline, and turns failures into a `GreeterError` (`UNREACHABLE`, `TIMEOUT`, `SERVER`,
  `UNKNOWN`).
- `ui/` holds an immutable `GreetingUiState` (`IDLE`, `LOADING`, `SUCCESS`, `ERROR`) exposed as
  `LiveData`. The ViewModel says *what* went wrong; `MainActivity` picks the wording from
  `strings.xml`, so messages can be translated and follow the device language.

### Decisions
- **Manual DI** with a `ViewModelProvider.Factory`. One screen and one dependency don't justify Hilt;
  the repository interface still lets tests swap in a fake.
- **Blocking stub on a single-thread executor**, results posted with `postValue`. Simple to read and
  to test; the channel and executor are shut down in `onCleared()`.
- **Server address in `BuildConfig`** (`10.0.2.2:50051` by default), overridable with
  `-PgreeterHost=<LAN IP>` for physical devices.

### Cases handled
- Empty or blank name: sent as `""`, the server answers "Hello, World!". Names are trimmed.
- Server down or unreachable, and a server that stops answering (5 s deadline): clear message
  plus a Retry button that resends the last name.
- Double taps: a second request is ignored while one is in flight, and the button is disabled.
- Rotation and theme changes: state lives in the ViewModel and survives.
- Keyboard: hidden on submit (button or keyboard action), so it never covers the result.
- Edge to edge (targetSdk 35): content stays clear of system bars, and status bar icons stay readable
  in light and dark themes.
- Screen readers: the result is a polite live region, so TalkBack announces greetings and errors.

### Tests
```
./gradlew :app:testDebugUnitTest
```
JVM unit tests, no emulator needed:
- `GrpcGreeterRepositoryTest`: real gRPC calls against an in-process fake server. Covers success,
  name trimming, mapping of every status code, and shutdown.
- `MainViewModelTest`: a fake repository drives the state machine. Covers loading/success/error,
  the double-submit guard, retry, blank names, and cleanup in `onCleared()`.

### Known limits
- `GreeterError.UNKNOWN` (a non-gRPC failure during the call) has no test: there is no realistic
  way to trigger it.
- Plaintext only, because the provided server has no TLS.
- `lintDebug` reports no issues in the added code; the remaining warnings are about the
  scaffold's dependency versions and targetSdk, left as provided.

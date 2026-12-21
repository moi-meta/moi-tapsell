# moi-tapsell

Use [moi-tapsell 0.2.0](https://github.com/moi-meta/moi-tapsell/tree/v0.2.0) with [moi 0.85](https://github.com/moi-meta/moi/blob/v0.85.0/docs/sdk-upgrades.md). The catalog also admits 1.0.0-rc.1, 1.0.0-rc.2 and stable 1.0.x. For an older SDK, keep [0.1.2](https://github.com/moi-meta/moi-tapsell/tree/v0.1.2) and its original pins.

Tapsell mediation banners for inline and docked placements in moi Android apps.

The [sample app](example/main.moi) on `main` uses [moi 0.85.0 syntax](https://github.com/moi-meta/moi/blob/v0.85.0/docs/language.md). For older SDKs, use the matching package tag.

[Install 0.2.0](https://github.com/moi-meta/moi-tapsell/releases/tag/v0.2.0) with moi 0.85.0 to 1.0.x. Targets Android arm64-v8a and x86_64. This is an independent community adapter using moi’s experimental [native view host](https://github.com/moi-meta/moi/blob/v0.60.1/docs/native-views.md).

The [editor metadata](moi-editor.json) ships with this version. Run `moi deps .` in your project to load it in VS Code and Zed. For an older SDK, keep the [previous release](https://github.com/moi-meta/moi-tapsell/releases/tag/v0.1.1).

## Try the [sample](example/main.moi)

Copy [example](example/) into a writable directory and run the commands below there. Set `MOI_PUBLIC_TAPSELL_APP_KEY` and `MOI_PUBLIC_TAPSELL_ZONE` to the vendor-provided test values. The flavor supplies `tapsellAppKey` to the Android manifest. `zone` is the banner placement passed to the view. Mount only after your app has handled the applicable privacy choices. Public settings are visible in the APK. Never put signing keys, service credentials or server secrets in the manifest.

```sh
moi add moi-tapsell@0.2.0 --flavor myket
moi build . --flavor myket --target arm64-v8a --release --write-lock
# Review the resolved dependencies and SHA-256 values before packaging.
moi build . --flavor myket --target arm64-v8a --release --offline
```

Use `x86_64` for the emulator. Commit the project pins and Maven locks per mode and ABI. [Sign the release](https://github.com/moi-meta/moi/blob/v0.60.1/docs/distribution.md) before installation. Keep Android imports inside Android targets. Importing the library activates its native dependencies. Install the matching pair in one flavor if desired and keep the two stores in separate flavors.

```scheme
(import moi-tapsell:ads)

(ads/dock :banner zone #f)
```

## API

Use `(ads/banner key unit request)` for a 320 × 50 dp inline element. Allow enough space to show the full creative. `(ads/dock key unit request)` reserves a measured bottom strip after loading. Mount a single dock in the root stack. The unit is a Tapsell banner zone ID.

Start with `#f`. Store `(ads/retry 1)` in your model for a user-requested reload. Increase the number for each command. A redraw with the same request does nothing. Removing the key destroys the banner. Pausing releases the banner and invalidates outstanding loads. Resume requests a fresh placement. A late successful response is destroyed even after unmount.

Handle `(native-view key kind data width height)` in the reducer. Kinds are strings. `loaded`, `impression` and `clicked` report the banner lifecycle. `error` carries a reason. The host can also send `size` in dp. Do not retry in a tight loop or trigger ad interactions from code.

## Dependencies and checks

This package pins only its direct SDK dependencies. Gradle selects transitive versions for the app. After an upgrade, regenerate and review the locks for each affected build mode, flavor and ABI before committing them. Check both classpaths and the artifact digests. Normal builds verify the existing locks.

Tapsell 1.4.0 and its legacy mediation adapter 1.4.0. Review merged network, Wi-Fi and advertising ID permissions. Configure only the adapters you intend to use. See [Tapsell](https://tapsell.ir/).
Check the merged manifest and [exact Maven pins](moi-package.json). Review vendor terms and data disclosures before distributing. The wrapper is MIT licensed. Third-party SDKs retain their own terms.

For the host checks, use [moi 0.61.0 or later](https://github.com/moi-meta/moi/blob/main/docs/testing.md#testing-an-app). Run `scheme --libdirs "path/to/moi/scheme;src" --script tests/check.ss` with Chez on Windows. Use a colon between directories on Unix. This checks request construction and validation. Test lifecycle and error paths on Android. Use test inventory only. Verify dismissal, remounting and a failed load.

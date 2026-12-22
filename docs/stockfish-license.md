# Stockfish Android integration and licensing

An engine file is now present at
`app/src/main/jniLibs/arm64-v8a/libstockfish.so` (100,695,968 bytes). Its ELF
header identifies an AArch64 (`EM_AARCH64`) executable. The connected-phone
smoke test successfully launched it, completed UCI initialization, and applied
a legal opening move through the chess rules. Its source project, build
provenance, author attribution, exact Stockfish revision, and license notice
were not supplied with the file; the filename and UCI compatibility do not
establish its exact upstream revision or licensing provenance.

The Android adapter executes the file directly from
`context.applicationInfo.nativeLibraryDir`; it does not copy it to writable
storage. Only `arm64-v8a` is currently provided, so other ABIs remain
unavailable. The app enables legacy JNI packaging so the executable is
extracted to that native-library directory.

## Release artifact record

| Field | Current value |
| --- | --- |
| File | `app/src/main/jniLibs/arm64-v8a/libstockfish.so` |
| ABI | `arm64-v8a` |
| SHA-256 | `FFD8FC2004D3D19F9FDAB95D84C92709AEA92E8D3AF405EDA0B281B23CF1DAF8` |
| Size | `100,695,968` bytes |
| UCI smoke test | Passed on Z2577 / Android 16 |
| Upstream project URL | `[fill with exact source/build URL before release]` |
| Exact release tag or commit | `[fill before release]` |
| Build author / copyright notices | `[confirm from the source build]` |
| GPL license file / version | `[include verified GPLv3 license and notices]` |
| Corresponding-source download URL | `[publish exact source, patches, and build scripts]` |

Recompute and verify the checksum against the release artifact after every
engine replacement. Do not treat the successful UCI smoke test as evidence of
upstream identity or licensing provenance.

Stockfish is distributed under GNU GPL version 3. Before any public release,
complete and verify every item below for the exact executable:

- [ ] Record its upstream source URL, exact tag/commit, author, and copyright
      notices.
- [ ] Include the applicable GPLv3 license text and notices in the app's
      distribution materials.
- [ ] Identify local modifications and include all patches.
- [ ] Publish the complete corresponding source, build scripts, and necessary
      build instructions/toolchain details at the recorded URL.
- [ ] Keep that source offer available for the period and by the method
      required by the GPLv3 distribution option selected.
- [ ] Assess whether GPLv3 installation-information requirements apply to the
      distributed app/device combination and include them if required.
- [ ] Rebuild or independently verify the binary against the source, then record
      the resulting checksum and test evidence.

The current repository does not yet contain corresponding source or verified
attribution evidence. See the
[Stockfish source repository](https://github.com/official-stockfish/Stockfish)
and [GNU GPLv3](https://www.gnu.org/licenses/gpl-3.0.html).

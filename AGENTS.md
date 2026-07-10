# NextUp Agent Instructions

NextUp is a Smithware Studios Android app. Before release or DevHub work, keep
`PROJECT_CONTEXT.md`, GitHub Releases, and DevHub metadata aligned.

## Product Rules

- Keep v1 local-first.
- Do not add login, social accounts, social feeds, review-community features, cloud sync, paid APIs, or network upload behavior without explicit approval.
- Preserve the promise: "Save it now. Pick it later."
- Keep manual entry useful; title plus media type must remain enough to save an item.
- Design metadata lookup as an optional future layer, not an MVP dependency.

## Release Rules

- Build with the local Android toolchain documented in `README.md`.
- Publish Android updates as GitHub Releases with APK assets when release/publish is requested.
- DevHub detects releases from APK-backed GitHub Releases, not source pushes alone.

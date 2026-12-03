# Contributing
- Keep Android host operations separate from guest Linux operations.
- Never describe Debian ELF applications as Android APKs.
- Do not weaken SELinux globally or modify read-only Android partitions.
- Treat package metadata and archives as untrusted input.
- Add unit tests for parsing, archive handling, version comparison and package-state transitions.
- Document device-specific assumptions and distinguish tested behavior from planned behavior.
- Run ./gradlew test before submitting core changes.

# Reviewed Google Play update notes

For every new AAB, first send the proposed popup text to the owner in chat.
After they review it, commit the approved version as `<versionCode>.md`, e.g. `6.md` for version code 6.
Use headings as needed (omit empty groups):

```markdown
### New
- Feature: short description of the actual addition.

### Improved
- Feature: short description of the improvement.

### Fixed
- Problem: what was corrected.

### Removed
- Feature: what was removed.
```

Danish headings Nyt, Forbedret, Rettet and Fjernet also work. The app translates the category labels.
Do not confuse GitHub APK release numbers with Play version codes. Google Play alone determines whether an update is available, and the exact code's reviewed notes are displayed before the update and bundled for the installed What's new card.

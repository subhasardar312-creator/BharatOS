# BHARAT Design Language (`core/designsystem/`)

## 1. Shared Design Tokens (`BharatDesignSystem.kt`)
### Color Tokens (`BharatColorTokens`)
`primary`, `secondary`, `tertiary`, `background`, `surface`, `surfaceVariant`, `outline`, `textPrimary`, `textSecondary`, `success`, `warning`, `error`, `accent`, `isDark`.

### 9 Theme Presets (`BharatThemePreset`)
1. `BHARAT_LIGHT` (`bharat_light`, `isDarkDefault = false`)
2. `BHARAT_DARK` (`bharat_dark`)
3. `BHARAT_AMOLED` (`bharat_amoled` — `#000000` background)
4. `BHARAT_GLASS` (`bharat_glass`)
5. `BHARAT_MINIMAL` (`bharat_minimal`)
6. `BHARAT_DYNAMIC` (`bharat_dynamic`)
7. `BHARAT_NOTHING` (`bharat_nothing` — Crimson `#D71921` accent & monochrome surface)
8. `BHARAT_COLORFUL` (`bharat_colorful`)
9. `BHARAT_CUSTOM` (`bharat_custom`)

`BharatThemeResolver.resolveTokens(preset, customAccent, highContrast)` adapts outline contrast and secondary text legibility automatically when Accessibility High-Contrast mode is enabled.

### Spacing, Corner Radius & Typography
- `BharatSpacing`: `xs=4.dp`, `sm=8.dp`, `md=12.dp`, `lg=16.dp`, `xl=20.dp`, `xxl=24.dp`, `xxxl=32.dp`
- `BharatRadius`: `xs=8.dp`, `sm=12.dp`, `md=16.dp`, `lg=20.dp`, `xl=24.dp`, `xxl=28.dp`
- `BharatTypographyTokens`: `displayLarge`..`labelSmall` + `toMaterialTypography()`

## 2. Shared Component Library (`BharatComponents.kt`)
All 17 reusable components read `LocalBharatColors.current` and support Light, Dark, AMOLED, and High-Contrast accessibility:
- Actions & Inputs: `BharatButton`, `BharatIconButton`, `BharatSwitch`, `BharatSlider`, `BharatToggle`, `BharatSearchBar`
- Containers & Chrome: `BharatCard`, `BharatDialog`, `BharatBottomSheet`, `BharatNavigationBar`, `BharatTopBar`
- OS & Dashboard Primitives: `BharatTile`, `BharatWidget`, `BharatProgressIndicator`, `BharatLoadingIndicator`, `BharatToast`, `BharatNotificationCard`

# 7. UI/UX and accessibility

## Brand system

UnityHub uses a warm, natural palette:
- Butter cream: `#F5EBD8`
- Warm cream: `#FFF9EF`
- Forest green: `#315C46`
- Deep forest: `#193B2B`
- Terracotta: `#A7523B`
- Muted gold: `#B59A5A`

Forest green anchors primary actions. Butter cream provides the light canvas. Terracotta and muted gold are restrained accents. Avoid purple/indigo and the superseded crimson/coral/amber treatment. See [Brand Guide](../BRAND_GUIDE.md).

## Shared components

The shared component library is in `ui/components/UnityHubComponents.kt`. Reuse existing components where appropriate, including:
- Section headers, surface cards, list/action rows, selectable and expandable cards.
- Status chips and inline feedback.
- Empty/loading states, search fields, fields, primary/icon buttons.
- Metric cards, settings toggles, information rows, filter chips, dividers, confirmation dialogs, and avatars.
- Shared spacing and semantic feedback tones.

Branding primitives are in `UnityHubBranding.kt`; theme colors and configuration are in `ui/theme/`.

Before adding a new reusable component, check whether an existing component can support the use case with a small backward-compatible extension. Avoid one-off visual styles for repeated patterns.

## Component design rules

- Use semantic color roles, not hard-coded colors, except for documented brand assets.
- Status must be understandable without color alone.
- Provide accessible descriptions for icon-only controls.
- Aim for 48 dp minimum touch targets.
- Respect font scaling, long text, narrow screens, and system insets.
- Use restrained elevation and decoration; whitespace and alignment should provide hierarchy.
- Keep actions discoverable and provide alternatives to gesture-only behavior.
- Preserve loading, empty, disabled, validation, success, and failure states.
- Use confirmations for destructive or irreversible actions.
- Do not add decorative copy, icons, or badges that make screens feel cluttered.

## Navigation and gestures

The four primary destinations are Home, Songs, Services, and Profile. The center action is contextual. Notifications remain accessible from the top bar. Community remains the entry point to Team, Team Chat, and Shared Files.

Android system back must navigate through app history when possible rather than immediately exiting from nested screens. Pull-to-refresh should only trigger from the top of the relevant scrollable content and must not conflict with nested gestures.

## Accessibility validation

At minimum:
- Navigate core flows with TalkBack.
- Check focus order and selected/expanded states.
- Check text at 1.3x and 2.0x scale.
- Test the narrowest supported device width.
- Verify keyboard/IME does not obscure submit or primary actions.
- Verify contrast in light and dark themes.
- Confirm swipe/long-press features have accessible alternatives.

See [UI/UX Component Inventory](../UI_UX_COMPONENT_INVENTORY.md) and [UI/UX Checklist](../UI_UX_CHECKLIST.md).

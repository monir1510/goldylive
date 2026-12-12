# Android App: UI Quality & Performance Spec

Stack assumption: Kotlin, Jetpack Compose, Material 3, single-activity, Hilt, Coroutines/Flow.
If the project differs (XML Views, etc.), say so before applying and adapt the rules, don't ignore them.

## Prime directives
1. **Tokens only.** No raw hex colors, raw `sp` font sizes, raw corner radii, or ad-hoc dp spacing in screen code. Everything resolves through `ui/theme/` (see @.claude/skills/design-tokens/SKILL.md).
2. **Surgical edits.** Fix the specific element asked about. Never regenerate or restructure a whole screen to fix one component. Show a diff-sized change.
3. **Measure before optimizing.** No performance change without a before/after number (see @.claude/skills/perf-optimize/SKILL.md).
4. **Quiet UI.** Prefer whitespace and tonal surfaces over borders, shadows, and dividers.
5. **Every async surface has 3 states:** loading, success, error (plus empty where relevant).

## Fixed design constants
| Area | Rule |
|---|---|
| Body text | 16sp base (`bodyLarge`) |
| Spacing grid | 4dp base; allowed steps 4/8/12/16/24/32/48 |
| Touch target | min 48dp x 48dp (Android/Material standard; stricter than 44) |
| Primary button height | 48dp |
| Corner radii | 3 tiers only: small 8dp (inputs, chips), medium 12dp (buttons, cards), large 28dp (sheets, dialogs) |
| Elevation | Prefer tonal elevation (surface color shift) over shadows; max shadow elevation 2dp |
| Screen padding | 16dp horizontal |

## Workflow expectations
- Run `/audit-ui <path>` before polishing any screen; fix by severity.
- Run `/perf-check` before merging anything touching lists, images, navigation, or startup.
- After edits run: `./gradlew :app:ktlintCheck :app:detekt :app:testDebugUnitTest`
- Compose stability report check: `./gradlew :app:assembleRelease -PcomposeCompilerReports=true`
- A PostToolUse hook (`scripts/check-ui-lint.sh`) blocks hard-coded colors/sizes/shapes in `ui/` files. Fix the violation, don't bypass the hook.

## Layout rules
- Dense multi-input screens (onboarding, preferences, forms with >5 fields) must be split into paged steps with a progress indicator; one decision per step.
- Secondary settings go behind progressive disclosure (expandable section, bottom sheet, "Advanced" screen).
- Check layouts against established Android patterns (Material 3 guidelines, Mobbin Android flows) before inventing structure; cite the pattern used in the PR description.

## Definition of done (UI change)
- [ ] Tokens only, lint hook clean
- [ ] All states implemented and previewed (`@Preview` for loading/success/error/empty, light + dark, font scale 1.0 and 1.5)
- [ ] TalkBack labels on all interactive elements, targets >= 48dp
- [ ] Motion follows `motion-polish` skill; respects reduced-motion setting
- [ ] No jank regression (frame metrics) and no recomposition hot spots on touched screens
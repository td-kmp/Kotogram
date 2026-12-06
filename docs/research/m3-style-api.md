# Material 3 and the Style API: where Google is (read on 2026-12-04)

The developer asked how Google brings the Style API into material3 now ("Давай изучим из gerrit в экспериментах
Гугла"), because our styles cost "геттеры сеттеры и прочее".

## What is released, merged and in review

| Where | What | State |
|---|---|---|
| Our CMP 1.12.1 foundation | `Style`, `StyleScope` (capability interfaces: background, shape, border, content colour, text style, paddings, sizes, transforms), `StyleState` with `pressed`/`hovered`/`focused`/`selected`/`checked`/`disabled` and `StyleStateKey`, `Modifier.styleable`, `CustomStyle<ScopeT : CustomStyleScope>`, `CustomStyleScope : Density, CompositionLocalAccessorScope` | released, experimental, common code |
| androidx-main foundation (1.13 alpha) | adds `StyleProperty<T>`, `ProvidableStyleProperty`, `StylePropertyAccessorScope` (`getValue`, `getOrNull`, `isSet`), `StylePropertyCollector`, `StyleResolver`, `CommonStyle`, nested styles, `Fill`, `Shadows`, `Appearance`, `Placement` | merged, public, experimental; not in a CMP we can take (CMP stays on 1.12 for Nucleus#671) |
| androidx-main material3 | `style/StylePropertyFactories.kt` only | merged |
| Gerrit chain, Mariano Martin, all NEW | 4348769 SurfaceStyle and surface modifiers (ps 23, 2026-11-11); 4408235 Surface tests; 4348773 StyleLocals for Text and Icon; 4375293 ButtonStyle (ps 15, 2026-11-02); 4348770–4348774, 4348967 Switch, Slider, progress, TextField, RadioButton; 4348775 styled showcase in the M3 Catalog; 4422878 "Eliminate toResolvableStyle() via StyleScopeMarker and ResolvableStyle" (ps 3, 2026-11-16) | in review |

## How material3 shapes a component's style (4422878, the newest)

Each part does one thing:

- **A property** is a key with a default and, for animation, an interpolation: `internal object SurfaceStyleProperties
  { val Background = fillStylePropertyOf("Background"); val Shape = nonNullStylePropertyOf("Shape") { RectangleShape };
  val BorderWidth = dpStylePropertyOf("BorderWidth") { 0.dp } … }`.
- **A scope** is a marker interface. Markers inherit, so a button's style gets the surface's setters:
  `interface SurfaceStyleScopeMarker : BoxStyleScopeMarker`, `interface ButtonStyleScopeMarker : SurfaceStyleScopeMarker`.
- **A setter** is a one-line extension: `fun CustomStyleScope<SurfaceStyleScopeMarker>.background(color: Color) =
  SurfaceStyleProperties.Background.provide(Fill(color))`. 4348769's message: "The setters are interface members backed by
  internal style properties".
- **A style type** is a `fun interface` with its empty default as companion: `fun interface ButtonStyle :
  CustomStyle<ButtonStyleScopeMarker> { companion object : ButtonStyle { … applyStyle() {} } }`.
- **`then`** is one generic function in foundation: `infix fun <M> CustomStyle<M>.then(other: CustomStyle<M>)`. Earlier
  patch sets had one per style type, with a hand-written `*ScopeAdapter` and `toCommonStyle()`; 4422878 removes them.
- **Defaults** are properties on the component's defaults: `ButtonDefaults.style`, `outlinedStyle`, `textStyle`,
  `elevatedStyle`, `filledTonalStyle`. Each is `ButtonStyle { minSize(…); contentPadding(…); shape(…); background(…);
  StyleLocals.ContentColor provides …; textStyle(…); hovered { animate(…) { … } }; disabled { … } }`.
- **The component:**
  - a new overload, `Button(onClick, style: ButtonStyle, modifier, enabled, interactionSource, content)`;
  - `rememberUpdatedStyleState(interactionSource) { it.isEnabled = enabled }`;
  - a resolver over `defaultStyle then style`;
  - drawn by `Surface(styleResolver = …)`;
  - values read back through the accessor: `getValue(property)`.

## Ours, measured on 2026-12-04

Our `style/ComponentStyles.kt` was adapted from an earlier material3 `ComponentStyles.kt`. Every style is a scope class
whose properties are each a field and a setter (`var x = …; private set` + `fun x(value) { x = value }`), and each
style type has its own `then`:

- 23 scope classes, 2,313 lines;
- 309 fields and 287 setters;
- 24 `then` functions.

Of the 309 fields:
- 172 are theme values (colours, text styles, shapes);
- 59 are sizes that change in `laptop { }`;
- 78 are sizes that are the same in every look. Our own rule ([designsystem.md](../design/designsystem.md#adaptive-styles))
  makes those private constants, not style.

The largest scopes:

| Scope | Lines | Fields |
|---|---|---|
| `ChatListItem` | 440 | 62 |
| `TextField` | 174 | 24 |
| `OptionPicker` | 164 | 21 (12 of them fixed) |

Upstream's shape would cost a style property two lines, a key and a one-line setter, against about six now, and one
`then` for all.

## Decided on 2026-12-04: a bridge to the keys

The developer chose a bridge to upstream's keys over two alternatives: only tidying our scheme, or CMP 1.12.1's public
`Style` for simple components. That `Style` is the `styleable()` API androidx-main deprecated on 2026-10-21
("[Styles API] Deprecate the `styleable()` based API and types").

`style/StyleProperty.kt` is a subset of androidx-main's `StyleProperty.kt` and material3's
`StylePropertyFactories.kt`, without interpolation and locals. `ComponentStyleScope` keeps the provided values, as
`StylePropertyCollector` does.

`Switch` is the pilot:
- its file shrank from 437 lines to 355;
- 17 one-line setters replace 17 field and setter pairs, and the 17 keys sit at the bottom;
- its spring went to a private constant;
- the catalog's screenshots are unchanged: `verifyRoborazziJvm` fails only on `network-image`, as it does on the clean
  commit;
- iOS (metadata and `iosArm64`) and the JVM compile, and detekt passes.

Next: the other 22 component styles and 11 screen styles. The 78 sizes that are the same in every look become
constants on the way.

## Decided later on 2026-12-04: Compose Multiplatform 1.13 and the official resolver

- **The pin is gone.** Nucleus's dev builds moved to CMP 1.13 (Nucleus#671 closed on 2026-11-21). CMP 1.13.0's
  foundation ships the whole new API: `StyleProperty`, `CustomStyle`/`CustomStyleScope`, `CommonStyle`, `StyleResolver`,
  `Modifier.styleResolver`, `styleLocalOf` and `MutableStyleState`. The project moved to 1.13.0.
- **Styles resolve in a node, as in the official API** (the developer: "лучше сделать не в композиции а как в
  официальном апи"):
  - a component remembers `StyleResolver((XStyle.Adaptive then style).toCommonStyle(), state)` and binds it with
    `Modifier.styleResolver`;
  - it reads `resolver.resolve { X.value }` in layout and draw. A resolver can't be read before its node binds;
  - states (`checked {}`, `pressed {}`, `disabled {}`) live in the style;
  - component scopes are interfaces over `CustomStyleScope` with setters over keys, adapted to `CommonStyleScope` by
    delegation, as M3's `ButtonStyle` does in 4375293.

## The Switch pilot on foundation's API (2026-12-05)

`Switch` follows Google's styled Switch in review (4348770), with three differences:
- the track uses foundation's own properties and states, drawn by `stylePlacement` and `styleAppearance`;
- the thumb's size and colour are own keys read in its layout node and drawn by `appearance {}`. A nested `thumb {}`
  style left the whole style unresolved in 1.13.0;
- the ripple's radius is a constant, as in Google's switch.

Its pixels match the old implementation's in every catalog shot, compared by RGB: only the catalog's back arrow changed,
from CMP 1.13's antialiasing.

CMP 1.13 itself changed the antialiasing of vector icons slightly (at most 20 of 255 on most pages, more on thin
strokes of the icons page). The catalog's references were re-recorded on 1.13.0, except `network-image`, whose capture
lands mid crossfade.

## The other own components (2026-12-05)

Moved: `ScrollIndicator`, `QrCode`, `NetworkImage`, `Avatar`, `IconButton` with `GlassIconButton`, `FastScroller` and
`Checkbox`; `RichText` lost its style. They apply the resolver with foundation's `Modifier.styleable(resolver)`, the
same chain as our earlier `styledBox`, and as transitional as `stylePlacement` and the rest.

Compared by RGB with the old implementation:
- the catalog is unchanged except circular buttons with a background (`top-bar`'s prominent action, `icon-button`'s
  filled row): `clip()` and a shaped background anti-alias the edge twice, so its one-pixel ring is lighter (at most 55
  of 255). Foundation's own `styleable` does the same;
- the fast scroller's dragged thumb and bubble (`FastScrollerTest`) and 32 frames of the checkbox's check and uncheck,
  enabled and disabled (`CheckboxTransitionTest`), are identical; each test ran on both versions of the files.

### What 1.13.0 can't carry: the text of slots

- A resolver is readable only in layout and draw, once its node binds.
- Foundation's text style locals (`fontSize`, `contentColor`…) inherit down the layout tree, but `BasicText` doesn't
  read them, and M3's `Text` and `Icon` take `LocalContentColor` and `LocalTextStyle` in composition.
- Google's piece for that, 4348773 "StyleLocals for Text and Icon", is in review.
- `BasicTextField` takes its `textStyle`, colour included, in composition too.

That leaves the components whose look is mostly their slots' text: `ListItem`, `OptionPicker`, `ChatListItem` and the
fields (`TextField`, `SecureTextField`, `SearchField`, `PhoneNumberField`, `CodeField`).

### Decided: own `Text` and `Icon` (the developer, 2026-12-05: "Свои Text/Icon как StyleLocals")

- `Text` and `Icon` in `components` are Material 3's with one change: their colour is read in draw, from the style of
  the nearest styled ancestor. Ahead of M3's StyleLocals (4348773), so our own design.
- Order: an explicit `color`/`tint`, the text style's colour, the inherited `contentColor`, then `LocalContentColor`,
  so M3's containers keep colouring what they hold where no styled ancestor colours it.
- Proved in `ContentColorTest`: a child's resolver reads an ancestor's `contentColor` through unstyled nodes, and
  redraws when the ancestor's state changes; an own `styleLocalOf` inherits the same way.
- The app's 61 files moved to them; detekt forbids M3's `Text` and `Icon` outside the design system. The catalog was
  pixel-identical afterwards.

### Nested styles are broken in 1.13.0

`StylePropertyCollector.provide` returns early when `nestedStyleKeys != null`. The set is filled by the first
`provideNestedStyle` and never cleared (`startCollect` doesn't reset it), so a style that provides a nested style:
- drops every property after it on the first collection;
- drops every property on each later one (a state change), which is what left the Switch pilot's `thumb {}` blank;
- leaks the parent's own properties into a slot, and of several nested styles only the first reaches its slot.

The fix is aosp/4443804 "Fix nested style collection in StylePropertyCollector" (Kevin Most, 2026-11-20): `provide`
checks the key being applied, a slot's collector stops recording its siblings' keys, `startCollect` clears the keys.
On 2026-12-05 it was open, unreviewed, with expired presubmit votes; androidx-main and JetBrains' `jb-main` still have
the bug, and Maven has nothing after CMP 1.13.0.

Our shim (`style/StyleScopes.kt`, the developer's go-ahead on 2026-12-05), until a CMP release has the fix:
- `rememberStyleResolvers` gives a component two resolvers over one style: `properties` never passes a nested style on,
  so its collector never records a key; `nestedStyles` passes only the nested styles, so slots find them there;
- `rememberNestedStyleResolver(key, state)` is a slot's: it applies the nested style and marks which slot is being
  applied, so the parent's properties and the sibling keys aren't recorded on the slot's collector;
- a slot shares the component's `StyleState`, so `disabled {}` inside a slot's style follows the component;
- `NestedStylesTest` proves it: two slots, properties before and after the nested styles, a state change, no leak.

Components write the official shape (`headline { contentColor(…) }`). When CMP ships the fix, the shim's filtering
goes and the components stay as they are.

On the shim so far:
- `ListItem`'s slots (below);
- the fast scroller's `bubble {}`;
- the switch's `thumb {}` (colour and shape; its sizes stay keys `ThumbNode` reads, as M3's thumb animation needs them).

Compared by RGB with HEAD's implementation:
- the catalog is unchanged;
- the dragged frame of the fast scroller (`FastScrollerTest`) is identical;
- 48 frames of the switch turning on and off, enabled and disabled (`SwitchTransitionTest`), are identical.

`SwitchTransitionTest` and `CheckboxTransitionTest` only record frames into `build/` for such comparisons.

### `ListItem` (2026-12-05)

- Built-ins: `background`, `minHeight`, `contentPadding`, and `shape` with `clip()` per position (`groupShape(…)` sets
  the group's states: `GroupSingle`, `GroupFirst`, `GroupLast`).
- States: `disabled {}` and an own `TwoLine` key (its height and the text's lower inset).
- Slots take nested styles: `headline {}`, `overline {}`, `supporting {}`, `leading {}`, `trailing {}`; the text
  column's lower inset is a nested style too. Text roles stay in composition, as before.
- Compared by RGB: the catalog is unchanged except the rounded group corners (at most 5 of 255, a few dozen pixels on
  `list-item`, `fast-scroller`, `scroll-indicator`): the clip and the shaped background anti-alias them twice.
- `OptionPicker` keeps the old scheme: almost all its style is needed in composition (the match's `SpanStyle`, the
  emoji placeholder's size, the list's insets), as a screen's. Its rows are the new `ListItem`.

### `ChatListItem` (2026-12-05)

- **Slots and pills take nested styles:** `title {}`, `date {}`, `text {}`; `countBadge {}` (its own `MutedCountBadge`
  state), `openApp {}`, `label {}`, `warning {}`, `liveBadge {}`. Their `Text` and `Icon` inherit the colour.
- **What the row draws or tints itself keeps keys**, read in draw through `ChatListItemScope`'s `ColorProducer`s:
  status checks, story rings, markers, online and voice chat dots, tags, the topic highlight. `Text`, `Icon` and
  `invisibleInk` gained internal overloads that take a `ColorProducer`.
- **Geometry the row's measure policy reads is keys:** `avatarStart`, the baselines, gaps and ends.
- **What composition needs is constant per look** (`ChatListItemSizes`): the avatar, icon and thumbnail sizes and the
  text's line height (inline placeholders, text measurement). The author's and the draft's prefix colours are spans,
  so they come from the theme.
- **The container** is a key animated by the style (`animate(tween(300, EaseInOut))` over `Pinned` and `selected {}`).

Compared by RGB:
- the 30 renders of `ChatListItemReferenceTest` are identical, and its scores against the iPhone references unchanged;
- the catalog is unchanged except the ends of the "Open" pill, anti-aliased twice as the other clipped shapes;
- `ChatListItemContainerTest` holds the container to `animateColorAsState` within 1/255 in every frame of pinning,
  selecting and back.

### The fields (2026-12-05)

- **`TextField` and `SecureTextField`:**
  - geometry their layout reads is keys (`containerMinHeight`, `fieldPadding`, `iconGap`); `minWidth` is foundation's;
  - the container is drawn from keys: `containerShape`, `containerColor`, `indicatorThickness`, and `indicatorColor`,
    animated over `focused {}`, the `FieldError` state and `disabled {}`;
  - every slot is a nested style with Material 3's filled colours and its paddings: `title`, `suggestion`, `supporting`,
    `placeholder`, `mask`, `prefix`, `suffix`, `leadingIcon`, `trailingIcon`;
  - text roles stay in composition (`TextFieldTexts` per look); `BasicTextField` reads its text style there.
- **`SearchField`:** `SearchFieldStyleScope : TextFieldStyleScope` plus `shadowElevation`, drawn by a `graphicsLayer`
  that reads the style. The sidebar passes its text role internally. UIKit's search field takes the theme's colours
  and the look's height.
- **`PhoneNumberField`:** the card is styled (width, `containerShape` with `clip()`, colours, an indicator over focus
  and error); its rows' sizes, hint and separator are constant per look, as nothing restyles them.
- **`CodeField`:** `cell {}` with its own `CellActive` state and `FieldError`, animated over 200 ms; `supporting {}`;
  the cell size and gap are keys; the digit and shake animations are constants.
- **Focus** is fed into the style's state from `collectIsFocusedAsState` (a `Workaround:`): the style's node starts
  listening to the interaction source after the first frame, and a field focused before that kept its plain border.
- Compared by RGB: the catalog is unchanged on every field's page, focused, wrong and disabled ones included; the
  focused code cell's border, now foundation's `border`, matches `Modifier.border`.

That completes the own components. Material 3's wrappers, `OptionPicker` and the screens' styles keep the old scheme.


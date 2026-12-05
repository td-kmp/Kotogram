# Components: stable APIs for ChatListItem, TopBar and the particle effects

Written on 2026-12-04 (KTG-9). [U] marks what wasn't checked; "own design" marks what no source prescribes.

**Decided by the developer on 2026-12-04:**
- dust is a shared state with keys, as Haze is;
- `selected` is M3's separate overload;
- `navigation` is renamed to `navigationIcon`, and `subtitle` is added;
- for now only the ink and the APIs; Thanos comes with the messages screen.

**Done the same day, uncommitted:**
- **`ChatListItem`:**
  - two overloads, `onClick` and `selected` + `onClick`, over one private layout;
  - `combinedClickable` with `onLongClick` and its label;
  - `semantics(mergeDescendants)` with `selected`, without M3's `Role.RadioButton`: a chat list isn't a radio group;
  - the title, text and date slots provide their style and colour;
  - `selectedContainerColor` in its style, M3's `secondaryContainer` by default;
  - `MessageThumbnail` and `TopicIcon.Emoji` are plain `@Immutable class`es.
- **`TopBar`:**
  - `subtitle`: Material's look takes M3's `TopAppBar(title, subtitle, …)` (`ExperimentalMaterial3ExpressiveApi`), Apple's puts it under the title in the same slot;
  - `subtitleTextStyle` in its style, M3's `labelMedium` with `onSurfaceVariant`;
  - `navigationIcon`.
- **The ink:**
  - `core.designsystem.effect` holds the ink and the spoiler helpers;
  - `Modifier.invisibleInk(color = Unspecified, areas = null)` is public: the colour defaults to `LocalContentColor`,
    and the areas to the whole node;
  - spoilers are `addSpoiler(start, end)` and `spoilers(): List<TextRange>`;
  - the string annotation is no longer public.
- **Verified:**
  - the chat list's screenshots are identical to the pixel;
  - the catalog's references are unchanged except `top-bar`. Its description had changed before (the references were
    stale on the clean commit too); its bars compared identical once the 12 px shift was removed, and it was re-recorded.
- **Left as before:** `network-image` fails `verifyRoborazziJvm` on the clean commit as well: it is captured mid
  crossfade.

**Deferred:**
- **`InvisibleInkState` (reveal on tap)** waits for the messages screen: how text and media show through depends on the
  bubble. Content still hides itself (transparent glyphs, blur), and the ink only draws. The ink's areas cover the ink
  height, not the line box, so clipping the content out under them would leave parts of glyphs showing.
- **`withSpoiler`** isn't added: nothing would call it.

The developer asked for:
- APIs "нативное как в компоуз и расширяемое";
- ready functionality reused wherever possible;
- invisible ink perhaps grown into an API like dust-dissolve-android's, with the Thanos effect for deleted messages in
  the same place.

## 0. Sources (read 2026-12-04)

- **Material 3, 1.12.0-alpha03** (ours, from its sources jar):
  - `ListItem` has a passive overload and three interactive ones: `ListItem(onClick, …, onLongClick, onLongClickLabel,
    …, content)`, `ListItem(selected, onClick, …)` and `ListItem(checked, onCheckedChange, …)`.
  - Every `ListItem` slot gets its colour and text style through `ProvideContentColorTextStyle`, so a plain `Text` in a
    slot looks right.
  - `TopAppBar(title, subtitle, modifier, navigationIcon, actions, titleHorizontalAlignment, …, windowInsets, colors,
    scrollBehavior)`.
  - `AppBarRow { clickableItem(…) }` takes its items through a non-composable DSL.
- **androidx Compose API guidelines** ([[practices-compose-api]]):
  - slots;
  - `modifier` first among the optional parameters;
  - a nullable parameter means "absent";
  - state hoisted;
  - explicit inputs over CompositionLocals;
  - "Avoid grab-bag style parameters and classes".
- **[dust-dissolve-android](https://github.com/ismnoiet/repgem-catalog/tree/main/packages/android/dust-dissolve-android)**
  (MIT). Its API:
  - `DustDissolveController(config)` with `fire()`, `reset()`, `time` and `finished()`;
  - a container, `DustDissolveScope(controller) { }`, that draws the dust over its content and runs the clock;
  - `Modifier.dustSource(controller)` and `Modifier.dustTarget()`;
  - a configuration with five presets.

  Its implementation is Android only: an AGSL shader on 13+, `Modifier.composed`, positions in window coordinates, and
  pastel dots rather than the view's own pixels.
- **Compose UI 1.12.1, common code:**
  - `GraphicsLayer.record { }` and `suspend GraphicsLayer.toImageBitmap()`;
  - `Canvas.drawVertices` with an `ImageShader`.

  Our dust is already one `drawVertices` of textured quads ([spoiler-dust-rendering](../research/spoiler-dust-rendering.md)).
- **Haze 2.0.1** (in use): a shared `HazeState` with `Modifier.hazeSource(state)` and `Modifier.hazeEffect(state)`. It is
  the source-and-effect pattern of a multiplatform library we already depend on.
- **Telegram's Thanos** (behaviour only, not code):
  - the view is captured and hidden at once, and is drawn as particles that carry its own pixels;
  - the particles start to fly left to right;
  - the list closes the gap meanwhile.

## 1. Rules for all three

- **Interaction as in M3.** `onClick` comes first and is required where a component is always pressable. A selectable
  one gets the `selected` overload. Long press is `onLongClick` with its label.
- **Every slot provides the role's `LocalContentColor` and `LocalTextStyle`**, as M3's `ListItem` and our `TopBar`
  already do. A feature's own composable in a slot then looks right without the design system knowing it: this is the
  extensibility.
- **Parts that need several of the item's styles stay scope extensions** (`ChatListItemScope.Title`), as
  `AppBarRowScope.clickableItem` is.
- **Effects are `Modifier.Node`s with a hoisted `@Stable` state.** Its animations are suspend functions, as
  `ScrollState.animateScrollTo` and `SheetState.show` are. No controllers with `fire()`.
- **Looks stay in styles** (CLAUDE.md). No `XDefaults` for looks, and no configuration objects of many knobs.
- **A value that holds a composable is an `@Immutable class`**, as Compose's `InlineTextContent` is, not a `data class`:
  lambdas have no equality.

## 2. ChatListItem

Now:
- `ChatListItem(avatar, title, text, modifier, date, badges, pinned, separator, onClick: (() -> Unit)?, style,
  interactionSource)`;
- the slots get no locals, and the scope's members are internal;
- features mark spoilers with `addStringAnnotation(SPOILER_ANNOTATION, …)`.

Proposed:

```kotlin
@Composable
fun ChatListItem(
    onClick: () -> Unit,
    avatar: @Composable ChatListItemScope.() -> Unit,
    title: @Composable ChatListItemScope.() -> Unit,
    text: @Composable ChatListItemScope.() -> Unit,
    modifier: Modifier = Modifier,
    date: @Composable (ChatListItemScope.() -> Unit)? = null,
    badges: @Composable (ChatListItemScope.() -> Unit)? = null,
    pinned: Boolean = false,
    separator: ChatListItemSeparator = ChatListItemSeparator.Inset,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    style: ChatListItemStyle = ChatListItemStyle,
    interactionSource: MutableInteractionSource? = null,
)

// The open chat beside the list (desktop, tablets, the iPad): the selected colour and `selected` semantics.
@Composable
fun ChatListItem(selected: Boolean, onClick: () -> Unit, /* the rest as above */)
```

- **Long press** (Telegram's preview and actions) goes through foundation's `combinedClickable`.
- **Slot styles:** `title` gets the title style, `text` the preview's, `date` the date's, each with its content colour.
- **Spoilers in text** get a typed builder, as `withLink` and `withStyle` are: `AnnotatedString.Builder.withSpoiler { }`
  and `addSpoiler(start, end)`.
- **`MessageThumbnail` and `TopicIcon.Emoji`** become `@Immutable class`es.
- **Unchanged:** the parts (`Title`, `Message`, `Draft`, `Typing`, `Date`, `Badges`, `ChatAvatar`, `OpenAppButton`,
  `ArchivedChats`), `pinned`, `separator` and `style`.

## 3. TopBar

Now: `TopBar(modifier, title, navigation, actions: TopBarActionScope.() -> Unit, windowInsets, scrollBehavior, style,
content)`.

- **New: `subtitle`**, as in M3's `TopAppBar(title, subtitle)`, for the chat screen's status line.
- **Renamed: `navigation` → `navigationIcon`**, M3's name.
- **`actions` stays a non-composable DSL**, as `AppBarRow`'s is. It keeps `ImageVector` icons rather than slots, because
  the iOS override turns them into UIKit's bar buttons (own deviation, and a needed one).
- **`scrollBehavior` stays.** It already wraps M3's `TopAppBarState` with `exitUntilCollapsedScrollBehavior`.
- **`content` stays:** the area under the title, for the search field and the folder tabs.

## 4. Particles: invisible ink and dust in one place

Both live in one package, `core.designsystem.effect` in `components`, on one engine.

### The engine (internal)

It is today's code, moved:
- particles drawn as textured quads in one `drawVertices` (`drawSprites`);
- one frame clock;
- `FrameLayer` for Android's partial redraw;
- no frames while nothing moves.

### Invisible ink

Now it is the internal `Modifier.invisibleInk(color, areas)`, which never opens.

```kotlin
@Stable
class InvisibleInkState(revealed: Boolean = false) {
    val isRevealed: Boolean
    suspend fun reveal(origin: Offset) // the ink scatters from the tap and a circle opens the content
    suspend fun conceal()
}

@Composable
fun rememberInvisibleInkState(revealed: Boolean = false): InvisibleInkState

fun Modifier.invisibleInk(
    state: InvisibleInkState? = null, // null: ink that never opens (the chat list)
    color: ColorProducer? = null, // null: the content colour
    areas: (() -> List<Rect>)? = null, // null: the whole node (media)
): Modifier
```

A text spoiler is `withSpoiler`, with its rects taken from `TextLayoutResult` through Compose's own `getBoundingBox`.

### Dust (the Thanos effect)

A shared state between an area and its elements, like Haze's `hazeSource`/`hazeEffect` and like
`SharedTransitionLayout` + `sharedElement`:

```kotlin
@Stable
class DustState {
    suspend fun dissolve(keys: Collection<Any>)
}

@Composable
fun rememberDustState(): DustState

fun Modifier.dustHost(state: DustState): Modifier // the area where the dust flies, drawn over this node
fun Modifier.dustSource(state: DustState, key: Any): Modifier // an element that can turn into dust

// In the chat:
LazyColumn(Modifier.dustHost(dust)) {
    items(messages, key = { it.id }) { message ->
        MessageBubble(message, Modifier.dustSource(dust, key = message.id).animateItem())
    }
}
scope.launch { dust.dissolve(selectedIds); viewModel.delete(selectedIds) }
```

- **`dissolve(keys)`** does three things:
  - records each element (`GraphicsLayer.record`, then `toImageBitmap`);
  - hides it and hands its image and place to the host;
  - returns, so the caller can delete the messages while the host plays the dust.
- **Each particle is a piece of its image** (`drawVertices` with an `ImageShader`). The particles start left to right, as
  in Telegram. One call covers a batch of selected messages.
- **Taken from the library:**
  - the split into an area, a source and a state;
  - nothing to pay while idle;
  - no dust under "remove animations" [U: Compose has no common API for that setting].
- **Not taken:**
  - the AGSL erosion: Android 13+ only, and the particles replace the image at once anyway;
  - `Modifier.composed`: Compose recommends `Modifier.Node`;
  - window coordinates: positions are relative to the host;
  - `dustTarget` and the presets: Telegram has one look, and a style can add another later.

## 5. Order

1. The engine and invisible ink made public, with the chat list unchanged to the pixel.
2. Dust, with a catalog page.
3. ChatListItem's API and its callers, with the screenshots unchanged.
4. TopBar's `subtitle` and the rename.

Each step is checked by the catalog's screenshot tests and the chat list's.

## The chat row's buttons (2026-12-05)

- **The forum's topic** (`Message(onTopicClick = …)`) is a button of its own, as Telegram for iOS's
  `compoundTextButtonNode`:
  - only while the first topic is unread (`isFirstForumThreadSelectable = forumThread.isUnread`), when the highlight is drawn;
  - a node over the topics line and the text, clipped to the highlight's two rects (the first topic, the text line under
    it), as iOS's `hitTest` sends a touch to the button only inside those rects; a tap elsewhere is the row's;
  - not a text link: `LinkAnnotation` makes glyphs of one text layout clickable, while this area spans two layouts and
    their padding, and its press dims the highlight and the first topic too;
  - pressed, the highlight, the text and the first topic dim to 0.65 and come back in 0.2 s;
  - `ChatListItemTopicClickTest` holds it.
- **The app's "Open"** (`OpenAppButton`) is a button: `Role.Button` and the theme's press feedback. It isn't our
  `Button`, whose Material 3 minimum (58 × 40 dp, a 48 dp touch target) would grow the badge slot; Telegram for iOS has
  its own button there too (`actionButtonNode`, `openWebApp`).
- The chat list gives both the row's click for now: `ChatRoute` takes no topic, and mini apps aren't there yet.


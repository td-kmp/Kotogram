# Compose UI: an alignment line read after leaving a LookaheadScope throws (2026-12-10)

The desktop app crashed on a resize of its window across the list-detail breakpoint, in `ChatListItemTopics`'s measure (`baselineOr`, a read of a child's `FirstBaseline`). Reproduced in a plain Compose desktop test, without Nucleus, Navigation 3 or Material.

## Cause

Compose UI 1.13.0 (`ui-desktop` sources; androidx `main` the same on 2026-12-10):

- `LayoutNode.lookaheadRoot`'s setter, given `null` (the node left every `LookaheadScope`, "more likely when movableContent moves from a parent in a LookaheadScope to a parent not in a LookaheadScope", its own comment), calls `layoutDelegate.onRemovedFromLookaheadScope()`, which drops `lookaheadPassDelegate`, but leaves the coordinators' `lookaheadDelegate`s.
- `InnerNodeCoordinator.calculateAlignmentLine` asks `lookaheadDelegate?.calculateAlignmentLine(...)` first; `LookaheadDelegateImpl.calculateAlignmentLine` reads `alignmentLinesOwner`, which is `layoutNode.layoutDelegate.lookaheadAlignmentLinesOwner!!`, now null: `NullPointerException` at `LookaheadDelegate.kt:629`.
- Only a node whose outer coordinator is its `InnerNodeCoordinator` (no layout modifier) hits it; a `BasicText` with its modifiers didn't.

In the app: Material's `ThreePaneScaffold` (`ThreePaneScaffold.kt:155`) is a `LookaheadScope`, and Navigation 3's `SceneSetupNavEntryDecorator` moves each entry's content between scenes with `movableContentOf`. Below the two-pane width the list's entry moves into a single pane scene outside any `LookaheadScope`. Before 2026-12-10 the old display had a `SharedTransitionLayout` (a `LookaheadScope`) around its scenes, so a moved node changed lookahead roots instead of losing one.

## Workaround

`KotogramNavGraph`'s tabs `NavDisplay` sits in a `SharedTransitionLayout` and takes it as `sharedTransitionScope` (Navigation 3's own parameter). With the outer scope the repro below passes.

## Repro (JVM, `runDesktopComposeUiTest`)

```kotlin
var inLookahead by mutableStateOf(true)
setContent {
    val reader = remember {
        movableContentOf {
            Layout(content = { Box { BasicText("Topic") } }) { measurables, constraints ->
                val placeable = measurables.first().measure(constraints)
                placeable[FirstBaseline]
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
        }
    }
    if (inLookahead) LookaheadScope { reader() } else Box { reader() }
}
waitForIdle()
inLookahead = false
waitForIdle() // NullPointerException at LookaheadDelegate.getAlignmentLinesOwner
```

Not filed yet: for Google's issue tracker (Compose UI) with this repro.

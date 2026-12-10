package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.ui.graphics.vector.ImageVector
import com.xbot.kotogram.core.designsystem.component.TopAppBarItem
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRect
import platform.CoreGraphics.CGRectEqualToRect
import platform.CoreGraphics.CGRectIsEmpty
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGRectZero
import platform.CoreGraphics.CGSize
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIBarButtonItem
import platform.UIKit.UIBarButtonItemStyle
import platform.UIKit.UIColor
import platform.UIKit.UIEvent
import platform.UIKit.UIImage
import platform.UIKit.UILayoutFittingExpandedSize
import platform.UIKit.UINavigationBar
import platform.UIKit.UINavigationBarAppearance
import platform.UIKit.UINavigationItem
import platform.UIKit.UISemanticContentAttributeForceLeftToRight
import platform.UIKit.UISemanticContentAttributeForceRightToLeft
import platform.UIKit.UIView
import platform.UIKit.accessibilityLabel
import platform.darwin.NSObject

// Hack: UIKit's navigation bar lies over the Compose scene, clear but for its items; where it would put a title, touches go through to Compose's.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class SystemTopAppBar {
    val view: UIView = ContainerView()
    var onNavigationClick: (() -> Unit)? = null
    var onActionClick: ((Int) -> Unit)? = null
    var onTitleArea: ((left: Double, width: Double) -> Unit)? = null

    private val titleSlot = TitleSlotView().apply {
        translatesAutoresizingMaskIntoConstraints = false
        onLayout = { reportTitleArea() }
    }
    private val bar = PassthroughNavigationBar(titleSlot)
    private val item = UINavigationItem(title = "")
    private var navigation: UIBarButtonItem? = null
    private var actions: List<UIBarButtonItem> = emptyList()

    // Workaround: a bar button item holds its target weakly, so the bar keeps them.
    private var targets: List<BarItemTarget> = emptyList()
    private var structure: List<ItemKind>? = null
    private var titleArea: Pair<Double, Double>? = null

    init {
        view.addSubview(bar)
        item.titleView = titleSlot
        bar.setItems(listOf(item), animated = false)
        val appearance = UINavigationBarAppearance().apply { configureWithTransparentBackground() }
        bar.standardAppearance = appearance
        bar.compactAppearance = appearance
        bar.scrollEdgeAppearance = appearance
    }

    fun setFrame(
        frame: CValue<CGRect>,
        visible: CValue<CGRect>,
    ) {
        view.hidden = CGRectIsEmpty(visible)
        if (!CGRectEqualToRect(view.frame, visible)) view.setFrame(visible)
        val inView = visible.useContents {
            val left = origin.x
            val top = origin.y
            frame.useContents { CGRectMake(origin.x - left, origin.y - top, size.width, size.height) }
        }
        if (!CGRectEqualToRect(bar.frame, inView)) bar.setFrame(inView)
        view.clipsToBounds = !CGRectEqualToRect(frame, visible)
        bar.layoutIfNeeded()
        reportTitleArea()
    }

    fun setAppearance(
        dark: Boolean,
        rightToLeft: Boolean,
    ) {
        bar.overrideUserInterfaceStyle = interfaceStyle(dark)
        bar.semanticContentAttribute = if (rightToLeft) {
            UISemanticContentAttributeForceRightToLeft
        } else {
            UISemanticContentAttributeForceLeftToRight
        }
    }

    fun setItems(
        navigationItem: TopAppBarItem?,
        actionItems: List<TopAppBarItem>,
        images: Map<ImageVector, UIImage?>,
        content: UIColor,
        accent: UIColor,
    ) {
        val structure = listOfNotNull(navigationItem).map(::ItemKind) + actionItems.map(::ItemKind)
        if (structure != this.structure) {
            this.structure = structure
            val navigationTarget = BarItemTarget { onNavigationClick?.invoke() }
            val actionTargets = actionItems.indices.map { index -> BarItemTarget { onActionClick?.invoke(index) } }
            targets = actionTargets + navigationTarget
            navigation = navigationItem?.let { barItem(it, images, navigationTarget) }
            actions = actionItems.mapIndexed { index, action -> barItem(action, images, actionTargets[index]) }
            item.leftBarButtonItems = listOfNotNull(navigation)
            item.rightBarButtonItems = actions.reversed()
        }
        navigationItem?.let { source -> navigation?.let { update(it, source, images, content, accent) } }
        actions.forEachIndexed { index, barItem -> update(barItem, actionItems[index], images, content, accent) }
        bar.layoutIfNeeded()
        reportTitleArea()
    }

    private fun barItem(
        source: TopAppBarItem,
        images: Map<ImageVector, UIImage?>,
        target: BarItemTarget,
    ): UIBarButtonItem {
        val icon = source.icon
        val plain = UIBarButtonItemStyle.UIBarButtonItemStylePlain
        val barItem = if (icon != null) {
            UIBarButtonItem(image = images[icon], style = plain, target = target, action = ActionSelector)
        } else {
            UIBarButtonItem(title = source.label, style = plain, target = target, action = ActionSelector)
        }
        if (source.prominent && hasLiquidGlass) barItem.style = UIBarButtonItemStyle.UIBarButtonItemStyleProminent
        return barItem
    }

    private fun update(
        barItem: UIBarButtonItem,
        source: TopAppBarItem,
        images: Map<ImageVector, UIImage?>,
        content: UIColor,
        accent: UIColor,
    ) {
        val icon = source.icon
        if (icon != null) {
            images[icon]?.let { if (barItem.image != it) barItem.image = it }
        } else if (barItem.title != source.label) {
            barItem.title = source.label
        }
        if (barItem.accessibilityLabel != source.label) barItem.accessibilityLabel = source.label
        if (barItem.enabled != source.enabled) barItem.enabled = source.enabled
        barItem.tintColor = if (source.prominent) accent else content
    }

    private fun reportTitleArea() {
        val area = titleSlot.convertRect(titleSlot.bounds, toView = bar).useContents { origin.x to size.width }
        if (area == titleArea) return
        titleArea = area
        onTitleArea?.invoke(area.first, area.second)
    }
}

private data class ItemKind(
    val text: Boolean,
    val prominent: Boolean,
) {
    constructor(item: TopAppBarItem) : this(text = item.icon == null, prominent = item.prominent)
}

@OptIn(BetaInteropApi::class)
private class BarItemTarget(
    private val onAction: () -> Unit,
) : NSObject() {
    @ObjCAction
    fun act() {
        onAction()
    }
}

private val ActionSelector = NSSelectorFromString("act")

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class ContainerView : UIView(frame = CGRectZero.readValue()) {
    override fun hitTest(
        point: CValue<CGPoint>,
        withEvent: UIEvent?,
    ): UIView? = super.hitTest(point, withEvent)?.takeIf { it != this }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class PassthroughNavigationBar(
    private val titleSlot: UIView,
) : UINavigationBar(frame = CGRectZero.readValue()) {
    override fun hitTest(
        point: CValue<CGPoint>,
        withEvent: UIEvent?,
    ): UIView? {
        val inSlot = titleSlot.convertPoint(point, fromView = this)
        return if (titleSlot.pointInside(inSlot, withEvent)) null else super.hitTest(point, withEvent)
    }
}

// Adapted from UISearchBar as a navigation item's title view: the expanded size makes UIKit give it the room between the items.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class TitleSlotView : UIView(frame = CGRectZero.readValue()) {
    var onLayout: (() -> Unit)? = null

    override fun intrinsicContentSize(): CValue<CGSize> = UILayoutFittingExpandedSize.readValue()

    override fun layoutSubviews() {
        super.layoutSubviews()
        onLayout?.invoke()
    }
}

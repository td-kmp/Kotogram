package com.xbot.kotogram.core.designsystem.component.platform

import androidx.compose.ui.graphics.vector.ImageVector
import com.xbot.kotogram.core.designsystem.component.NavigationSuiteItem
import com.xbot.kotogram.core.designsystem.component.isSelected
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CValue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.readValue
import kotlinx.cinterop.useContents
import platform.CoreGraphics.CGPoint
import platform.CoreGraphics.CGRectZero
import platform.UIKit.UIColor
import platform.UIKit.UIDevice
import platform.UIKit.UIEdgeInsets
import platform.UIKit.UIEdgeInsetsMake
import platform.UIKit.UIEdgeInsetsZero
import platform.UIKit.UIEvent
import platform.UIKit.UIImage
import platform.UIKit.UINavigationController
import platform.UIKit.UISearchController
import platform.UIKit.UISearchControllerDelegateProtocol
import platform.UIKit.UISearchResultsUpdatingProtocol
import platform.UIKit.UISearchTab
import platform.UIKit.UITab
import platform.UIKit.UITabBarController
import platform.UIKit.UITabBarControllerDelegateProtocol
import platform.UIKit.UITabBarControllerModeTabBar
import platform.UIKit.UITabBarControllerModeTabSidebar
import platform.UIKit.UITabBarControllerSidebar
import platform.UIKit.UITabBarControllerSidebarAnimatingProtocol
import platform.UIKit.UITabBarControllerSidebarDelegateProtocol
import platform.UIKit.UITabGroup
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.UIUserInterfaceSizeClassRegular
import platform.UIKit.UIView
import platform.UIKit.UIViewController
import platform.UIKit.navigationItem
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

// Hack: UIKit's tab bar lies over the Compose scene with tabs that show nothing, and what is not a bar lets touches through.
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal class SystemTabBar {
    val controller = TabBarController()
    val view: UIView = PassthroughView()
    val isPad = UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad
    var onSelect: ((Any) -> Unit)? = null
    var onSelectChild: ((Any) -> Unit)? = null
    var onQueryChange: ((String) -> Unit)? = null
    var onLayoutChange: (() -> Unit)? = null

    private val searchController = UISearchController(searchResultsController = null)
    private val searchHost = EmptyViewController()
    private val delegate = TabBarDelegate(this)
    private var structure: List<Any>? = null
    private var itemTabs: Map<Any, UITab> = emptyMap()
    private var childTabs: Map<Any, UITab> = emptyMap()
    private var searchTab: UITab? = null
    private var items: List<NavigationSuiteItem> = emptyList()
    private var searchKey: Any? = null
    private var isVisible = true

    init {
        view.addSubview(controller.view)
        controller.view.backgroundColor = UIColor.clearColor
        controller.delegate = delegate
        controller.sidebar.delegate = delegate
        controller.onLayout = { onLayoutChange?.invoke() }
        searchController.obscuresBackgroundDuringPresentation = false
        searchController.searchResultsUpdater = delegate
        searchController.delegate = delegate
        searchHost.navigationItem.searchController = searchController
    }

    val showsChildren: Boolean
        get() = controller.mode == UITabBarControllerModeTabSidebar &&
            !controller.sidebar.hidden &&
            controller.traitCollection.horizontalSizeClass == UIUserInterfaceSizeClassRegular

    fun setItems(
        items: List<NavigationSuiteItem>,
        images: Map<ImageVector, UIImage?>,
        searchKey: Any?,
        searchPlaceholder: String?,
    ) {
        this.items = items
        val groups = isPad && items.any { it.children.isNotEmpty() }
        val structure =
            items.flatMap { item -> listOf(item.key) + if (groups) item.children.map { it.key } else emptyList() } +
                listOfNotNull(searchKey)
        if (structure != this.structure) {
            this.structure = structure
            this.searchKey = searchKey
            setTabs(items, images, groups, searchKey != null)
        }
        if (searchPlaceholder != null) searchController.searchBar.placeholder = searchPlaceholder
        items.forEach { item -> itemTabs[item.key]?.update(item, images) }
        items.flatMap { it.children }.forEach { child -> childTabs[child.key]?.update(child, images) }
    }

    private fun setTabs(
        items: List<NavigationSuiteItem>,
        images: Map<ImageVector, UIImage?>,
        groups: Boolean,
        hasSearch: Boolean,
    ) {
        val itemTabs = LinkedHashMap<Any, UITab>()
        val childTabs = LinkedHashMap<Any, UITab>()
        val top = items.map { item ->
            if (groups && item.children.isNotEmpty()) {
                val children = item.children.map { child ->
                    emptyTab("child:${child.key}").also {
                        childTabs[child.key] =
                            it
                    }
                }
                UITabGroup(
                    title = item.label,
                    image = images[item.icon],
                    identifier = "group:${item.key}",
                    children = children,
                    viewControllerProvider = { _ -> EmptyViewController() },
                )
            } else {
                emptyTab("tab:${item.key}")
            }.also { itemTabs[item.key] = it }
        }
        val search = if (hasSearch) searchTab() else null
        this.itemTabs = itemTabs
        this.childTabs = childTabs
        this.searchTab = search
        controller.mode = if (groups) UITabBarControllerModeTabSidebar else UITabBarControllerModeTabBar
        controller.setTabs(top + listOfNotNull(search), animated = false)
    }

    private fun searchTab(): UITab {
        val navigation = UINavigationController(rootViewController = searchHost)
        navigation.view.backgroundColor = UIColor.clearColor
        if (!isPad) navigation.setNavigationBarHidden(true, animated = false)
        return UISearchTab(viewControllerProvider = { _ -> navigation }).also {
            if (hasLiquidGlass) it.automaticallyActivatesSearch = true
        }
    }

    fun select(selected: Any?) {
        val tab = when {
            selected != null && selected == searchKey -> searchTab

            else -> childTabs[selected]
                ?: itemTabs[selected]
                ?: items.firstOrNull { it.isSelected(selected) }?.let { itemTabs[it.key] }
        } ?: return
        val previous = controller.selectedTab
        if (previous == tab) return
        controller.selectedTab = tab
        when (searchTab) {
            tab -> dispatch_async(dispatch_get_main_queue()) {
                searchController.searchBar.searchTextField.becomeFirstResponder()
            }

            previous -> searchController.active = false
        }
    }

    fun setQuery(text: String) {
        if (searchController.searchBar.text.orEmpty() != text) searchController.searchBar.text = text
    }

    fun setVisible(visible: Boolean) {
        if (isVisible == visible) return
        isVisible = visible
        if (!visible) searchController.searchBar.resignFirstResponder()
        controller.setTabBarHidden(!visible, animated = true)
        onLayoutChange?.invoke()
    }

    fun setAppearance(
        dark: Boolean,
        tint: UIColor,
    ) {
        controller.overrideUserInterfaceStyle = interfaceStyle(dark)
        controller.view.tintColor = tint
    }

    // Hack: the tabs' content is where UIKit says how much the bar takes: their safe area grows by it, at the bottom of an iPhone and at the top of an iPad.
    fun contentInsets(root: UIView): CValue<UIEdgeInsets> {
        val content = controller.selectedViewController?.view ?: return UIEdgeInsetsZero.readValue()
        val outer = root.safeAreaInsets.useContents { doubleArrayOf(top, left, bottom, right) }
        return content.safeAreaInsets.useContents {
            UIEdgeInsetsMake(
                (top - outer[SAFE_TOP]).coerceAtLeast(0.0),
                (left - outer[SAFE_LEFT]).coerceAtLeast(0.0),
                (bottom - outer[SAFE_BOTTOM]).coerceAtLeast(0.0),
                (right - outer[SAFE_RIGHT]).coerceAtLeast(0.0),
            )
        }
    }

    fun didSelect(tab: UITab) {
        val child = childTabs.entries.firstOrNull { it.value == tab }?.key
        val item = itemTabs.entries.firstOrNull { it.value == tab }?.key
        when {
            tab == searchTab -> searchKey?.let { onSelect?.invoke(it) }
            child != null -> onSelectChild?.invoke(child)
            item != null -> onSelect?.invoke(item)
        }
    }

    fun didChangeQuery(text: String) {
        onQueryChange?.invoke(text)
    }

    // Hack: after the search's close button UIKit returns to the tab the search came from, so the navigation follows a turn of the run loop later.
    fun didDismissSearch() {
        dispatch_async(dispatch_get_main_queue()) {
            controller.selectedTab?.let(::didSelect)
        }
    }
}

@OptIn(BetaInteropApi::class)
internal class TabBarController : UITabBarController(nibName = null, bundle = null) {
    var onLayout: (() -> Unit)? = null

    override fun viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        onLayout?.invoke()
    }
}

private class TabBarDelegate(
    private val owner: SystemTabBar,
) : NSObject(),
    UITabBarControllerDelegateProtocol,
    UITabBarControllerSidebarDelegateProtocol,
    UISearchResultsUpdatingProtocol,
    UISearchControllerDelegateProtocol {
    override fun tabBarController(
        tabBarController: UITabBarController,
        didSelectTab: UITab,
        previousTab: UITab?,
    ) {
        owner.didSelect(didSelectTab)
    }

    override fun tabBarController(
        tabBarController: UITabBarController,
        sidebarVisibilityWillChange: UITabBarControllerSidebar,
        animator: UITabBarControllerSidebarAnimatingProtocol,
    ) {
        animator.addCompletion { owner.onLayoutChange?.invoke() }
    }

    override fun updateSearchResultsForSearchController(searchController: UISearchController) {
        owner.didChangeQuery(searchController.searchBar.text.orEmpty())
    }

    override fun didDismissSearchController(searchController: UISearchController) {
        owner.didDismissSearch()
    }
}

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
private class EmptyViewController : UIViewController(nibName = null, bundle = null) {
    override fun loadView() {
        view = EmptyContentView()
    }
}

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
private class EmptyContentView : UIView(frame = CGRectZero.readValue())

@OptIn(BetaInteropApi::class, ExperimentalForeignApi::class)
private class PassthroughView : UIView(frame = CGRectZero.readValue()) {
    override fun hitTest(
        point: CValue<CGPoint>,
        withEvent: UIEvent?,
    ): UIView? {
        val hit = super.hitTest(point, withEvent)
        return if (hit == null || hit == this || hit is EmptyContentView) null else hit
    }
}

private const val SAFE_TOP = 0
private const val SAFE_LEFT = 1
private const val SAFE_BOTTOM = 2
private const val SAFE_RIGHT = 3

private fun UITab.update(
    item: NavigationSuiteItem,
    images: Map<ImageVector, UIImage?>,
) {
    if (title != item.label) title = item.label
    images[item.icon]?.let { if (image != it) image = it }
    if (badgeValue != item.badge?.text) badgeValue = item.badge?.text
}

private fun emptyTab(identifier: String): UITab = UITab(
    title = "",
    image = null,
    identifier = identifier,
    viewControllerProvider = { _ -> EmptyViewController() },
)

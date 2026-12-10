import SwiftUI
import SharedUI

@main
struct KotogramApp: App {
    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea(.all)
                .onOpenURL { url in KotogramAppKt.openUri(uri: url.absoluteString) }
        }
    }
}

import WidgetKit
import SwiftUI

@main
struct OrlynWidgetBundle: WidgetBundle {
    var body: some Widget {
        NetWorthWidget()
        SpendingWidget()
        GoalWidget()
        QuickLogWidget()
    }
}

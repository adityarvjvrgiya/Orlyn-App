import SwiftUI
import UserNotifications

struct NotificationSettingsView: View {
    @AppStorage("pushEnabled") private var pushEnabled: Bool = true
    @AppStorage("logReminderEnabled") private var logReminderEnabled: Bool = false
    @AppStorage("logReminderTime") private var logReminderTime: Double = 72000 // 8pm default
    @AppStorage("logReminderFrequency") private var logReminderFrequency: String = "daily"
    
    @State private var reminderDate: Date = Date()
    @State private var permissionGranted = false
    @State private var showPermissionAlert = false
    
    var body: some View {
        Form {
            Section("Global Notifications") {
                Toggle(isOn: $pushEnabled) {
                    Label("Push Notifications", systemImage: "bell.badge.fill")
                }
                .onChange(of: pushEnabled) { _, enabled in
                    if enabled {
                        requestPermission()
                    } else {
                        UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
                    }
                }
            }
            
            Section("Logging Reminder") {
                Toggle(isOn: $logReminderEnabled) {
                    Label("Remind Me to Log", systemImage: "clock.fill")
                }
                
                if logReminderEnabled {
                    DatePicker("Time", selection: $reminderDate, displayedComponents: .hourAndMinute)
                    
                    Picker("Frequency", selection: $logReminderFrequency) {
                        Text("Daily").tag("daily")
                        Text("Weekly").tag("weekly")
                        Text("Monthly").tag("monthly")
                    }
                }
            }
            
            if !permissionGranted && (pushEnabled || logReminderEnabled) {
                Section {
                    Button {
                        requestPermission()
                    } label: {
                        Label("Grant Notification Permission", systemImage: "exclamationmark.triangle.fill")
                            .foregroundColor(.orange)
                    }
                }
            }
        }
        .navigationTitle("Notifications")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .onAppear {
            let seconds = logReminderTime
            let hours = Int(seconds) / 3600
            let minutes = (Int(seconds) % 3600) / 60
            var components = Calendar.current.dateComponents([.year, .month, .day], from: Date())
            components.hour = hours
            components.minute = minutes
            reminderDate = Calendar.current.date(from: components) ?? Date()
            
            checkPermission()
        }
        .onChange(of: reminderDate) { _, newDate in
            let comps = Calendar.current.dateComponents([.hour, .minute], from: newDate)
            logReminderTime = Double((comps.hour ?? 20) * 3600 + (comps.minute ?? 0) * 60)
            scheduleReminder()
        }
        .onChange(of: logReminderEnabled) { _, enabled in
            if enabled {
                requestPermission()
                scheduleReminder()
            } else {
                UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: ["logReminder"])
            }
        }
        .onChange(of: logReminderFrequency) { _, _ in
            if logReminderEnabled { scheduleReminder() }
        }
        .alert("Notifications Disabled", isPresented: $showPermissionAlert) {
            Button("Open Settings") {
                #if os(iOS)
                if let url = URL(string: UIApplication.openSettingsURLString) {
                    UIApplication.shared.open(url)
                }
                #endif
            }
            Button("Cancel", role: .cancel) { }
        } message: {
            Text("Please enable notifications in Settings to receive reminders.")
        }
    }
    
    // MARK: - Permission
    
    private func checkPermission() {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            DispatchQueue.main.async {
                permissionGranted = settings.authorizationStatus == .authorized
            }
        }
    }
    
    private func requestPermission() {
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { granted, _ in
            DispatchQueue.main.async {
                permissionGranted = granted
                if !granted {
                    showPermissionAlert = true
                }
            }
        }
    }
    
    // MARK: - Scheduling
    
    private func scheduleReminder() {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: ["logReminder"])
        
        guard logReminderEnabled && pushEnabled else { return }
        
        let content = UNMutableNotificationContent()
        content.title = "Time to Log! 📝"
        content.body = "Don't forget to log your transactions today."
        content.sound = .default
        
        let comps = Calendar.current.dateComponents([.hour, .minute], from: reminderDate)
        
        var dateComponents = DateComponents()
        dateComponents.hour = comps.hour
        dateComponents.minute = comps.minute
        
        switch logReminderFrequency {
        case "weekly":
            dateComponents.weekday = 1 // Sunday
        case "monthly":
            dateComponents.day = 1
        default:
            break // daily — just hour + minute
        }
        
        let trigger = UNCalendarNotificationTrigger(dateMatching: dateComponents, repeats: true)
        let request = UNNotificationRequest(identifier: "logReminder", content: content, trigger: trigger)
        
        center.add(request)
    }
}

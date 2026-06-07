import SwiftUI
import SwiftData

struct CategoryManagementView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \Category.sortOrder) private var categories: [Category]
    @State private var selectedType: CategoryType = .expense
    @State private var showingAdd = false
    
    private var filteredCategories: [Category] {
        categories.filter { $0.type == selectedType }
    }
    
    var body: some View {
        VStack(spacing: 0) {
            Picker("Type", selection: $selectedType) {
                Text("Expense").tag(CategoryType.expense)
                Text("Income").tag(CategoryType.income)
            }
            .pickerStyle(.segmented)
            .padding()
            
            List {
                ForEach(filteredCategories) { cat in
                    categoryRow(cat)
                }
                .onDelete { offsets in
                    for i in offsets {
                        let cat = filteredCategories[i]
                        if !cat.isDefault { modelContext.delete(cat) }
                    }
                }
            }
        }
        .navigationTitle("Categories")
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button { showingAdd = true } label: { Image(systemName: "plus") }
            }
        }
        .sheet(isPresented: $showingAdd) { AddCategorySheet(defaultType: selectedType) }
    }
    
    private func categoryRow(_ cat: Category) -> some View {
        HStack(spacing: 12) {
            let color = Color(hex: cat.colorHex)
            Image(systemName: cat.icon)
                .foregroundColor(color)
                .frame(width: 28, height: 28)
                .background(color.opacity(0.12))
                .clipShape(Circle())
            Text(cat.name).font(.subheadline)
            Spacer()
            if cat.isDefault {
                Text("Default").font(.caption2).foregroundColor(.secondary)
            }
        }
    }
}

// MARK: - Add Category Sheet

struct AddCategorySheet: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.dismiss) private var dismiss
    let defaultType: CategoryType
    
    @State private var name = ""
    @State private var selectedIcon = "tag.fill"
    @State private var selectedColor = "#007AFF"
    @State private var categoryType: CategoryType = .expense
    
    private let icons = [
        "tag.fill", "fork.knife", "car.fill", "bag.fill", "tv.fill",
        "bolt.fill", "heart.fill", "book.fill", "cart.fill", "house.fill",
        "airplane", "gift.fill", "briefcase.fill", "laptopcomputer", "gamecontroller.fill"
    ]
    private let colors = [
        "#FF9500", "#007AFF", "#FF2D55", "#AF52DE", "#FFCC00",
        "#FF3B30", "#5856D6", "#34C759", "#00C7BE", "#FF375F"
    ]
    
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Category Name", text: $name)
                    Picker("Type", selection: $categoryType) {
                        Text("Expense").tag(CategoryType.expense)
                        Text("Income").tag(CategoryType.income)
                    }
                }
                Section("Icon") {
                    iconGrid
                }
                Section("Color") {
                    colorGrid
                }
            }
            .navigationTitle("New Category")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveCategory() }
                        .disabled(name.isEmpty)
                }
            }
        }
        .presentationDetents([.medium, .large])
        .onAppear { categoryType = defaultType }
    }
    
    private var iconGrid: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 12) {
            ForEach(icons, id: \.self) { icon in
                let isSelected = selectedIcon == icon
                Image(systemName: icon).font(.title3)
                    .frame(width: 40, height: 40)
                    .background(isSelected ? Color(hex: selectedColor).opacity(0.2) : Color.clear)
                    .clipShape(Circle())
                    .overlay(Circle().stroke(isSelected ? Color(hex: selectedColor) : Color.clear, lineWidth: 2))
                    .onTapGesture { 
                        selectedIcon = icon
                        HapticManager.selection()
                    }
            }
        }
    }
    
    private var colorGrid: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 10) {
            ForEach(colors, id: \.self) { color in
                let isSelected = selectedColor == color
                Circle().fill(Color(hex: color)).frame(width: 30, height: 30)
                    .overlay(Circle().stroke(isSelected ? Color.primary : Color.clear, lineWidth: 2))
                    .onTapGesture { 
                        selectedColor = color
                        HapticManager.selection()
                    }
            }
        }
    }
    
    private func saveCategory() {
        let cat = Category(name: name, icon: selectedIcon, colorHex: selectedColor, type: categoryType)
        modelContext.insert(cat)
        HapticManager.success()
        dismiss()
    }
}

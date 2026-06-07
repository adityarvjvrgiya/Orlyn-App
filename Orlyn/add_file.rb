require 'xcodeproj'
project_path = '/Users/sarthakvijayvargiya/Documents/APPLE APP/Orlyn/Orlyn.xcodeproj'
project = Xcodeproj::Project.open(project_path)
target = project.targets.find { |t| t.name == 'Orlyn' }

# Navigate/Create Groups
main_group = project.main_group.find_subpath('Orlyn', false)
views_group = main_group.find_subpath('Views', false)
transactions_group = views_group.find_subpath('Transactions', false)

# Add file reference
file_path = 'Orlyn/Views/Transactions/TransactionFormSheet.swift'
file_ref = transactions_group.new_file('TransactionFormSheet.swift')

# Add to compile sources if not already there
unless target.source_build_phase.files_references.include?(file_ref)
  target.source_build_phase.add_file_reference(file_ref)
end

project.save

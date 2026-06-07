require 'xcodeproj'

project_path = 'Orlyn.xcodeproj'
project = Xcodeproj::Project.open(project_path)

widget_target_name = 'OrlynWidget'
widget_target = project.targets.find { |t| t.name == widget_target_name }

if widget_target.nil?
  puts "Widget target not found."
  exit 1
end

main_group = project.main_group
widget_group = main_group.groups.find { |g| g.name == widget_target_name } || main_group.new_group(widget_target_name, widget_target_name)

files_to_add = [
  'OrlynWidget/OrlynWidgetBundle.swift',
  'OrlynWidget/OrlynWidget.swift'
]

files_to_add.each do |file_path|
  file_ref = widget_group.new_reference(file_path.split('/').last)
  widget_target.source_build_phase.add_file_reference(file_ref)
end

project.save
puts "Successfully added files to Widget target."

require 'xcodeproj'

project_path = 'Orlyn.xcodeproj'
project = Xcodeproj::Project.open(project_path)

widget_target_name = 'OrlynWidget'
widget_target = project.targets.find { |t| t.name == widget_target_name }

if widget_target
  widget_target.remove_from_project
  puts "Removed widget target."
else
  puts "Widget target not found."
end

main_group = project.main_group
widget_group = main_group.groups.find { |g| g.name == widget_target_name }
if widget_group
  widget_group.remove_from_project
  puts "Removed widget group."
end

# Remove from Embed Foundation Extensions
main_target = project.targets.find { |t| t.name == 'Orlyn' }
if main_target
  embed_phase = main_target.build_phases.find { |p| p.is_a?(Xcodeproj::Project::Object::PBXCopyFilesBuildPhase) && p.name == 'Embed Foundation Extensions' }
  if embed_phase
    embed_phase.remove_from_project
    puts "Removed Embed Foundation Extensions phase."
  end
end

project.save
puts "Successfully cleaned up."

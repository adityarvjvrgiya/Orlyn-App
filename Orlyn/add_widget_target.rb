require 'xcodeproj'

project_path = 'Orlyn.xcodeproj'
project = Xcodeproj::Project.open(project_path)

# Main target
main_target = project.targets.find { |t| t.name == 'Orlyn' }

if main_target.nil?
  puts "Target 'Orlyn' not found."
  exit 1
end

widget_target_name = 'OrlynWidget'

# Check if target already exists
if project.targets.find { |t| t.name == widget_target_name }
  puts "Widget target already exists."
  exit 0
end

# Create the new target for App Extension
widget_target = project.new_target(:app_extension, widget_target_name, :ios, '17.0')

# Set Build Settings for the Widget Target
widget_target.build_configurations.each do |config|
  config.build_settings['PRODUCT_BUNDLE_IDENTIFIER'] = "com.orlyn.OrlynWidget"
  config.build_settings['INFOPLIST_FILE'] = "OrlynWidget/Info.plist"
  config.build_settings['ASSETCATALOG_COMPILER_APPICON_NAME'] = "AppIcon"
  config.build_settings['ASSETCATALOG_COMPILER_GLOBAL_ACCENT_COLOR_NAME'] = "AccentColor"
  config.build_settings['SWIFT_VERSION'] = "5.0"
  config.build_settings['TARGETED_DEVICE_FAMILY'] = "1,2"
  config.build_settings['SKIP_INSTALL'] = "YES"
  config.build_settings['GENERATE_INFOPLIST_FILE'] = "YES"
  config.build_settings['EXCLUDED_ARCHS[sdk=iphonesimulator*]'] = "i386"
end

# Create Group for Widget
main_group = project.main_group
widget_group = main_group.new_group(widget_target_name, widget_target_name)

# Add dependency to main target so it builds the widget
main_target.add_dependency(widget_target)

# Add widget extension to main app's embed app extensions build phase
embed_phase = main_target.build_phases.find { |p| p.is_a?(Xcodeproj::Project::Object::PBXCopyFilesBuildPhase) && p.name == 'Embed Foundation Extensions' }
if embed_phase.nil?
  embed_phase = main_target.new_copy_files_build_phase('Embed Foundation Extensions')
  embed_phase.dst_subfolder_spec = '13' # Plugins
end
file_ref = widget_target.product_reference
embed_phase.add_file_reference(file_ref)

project.save
puts "Successfully added Widget target."

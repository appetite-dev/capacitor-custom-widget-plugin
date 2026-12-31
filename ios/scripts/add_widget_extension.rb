# Adds the widget extension target to the Xcode project of the app, with the widgets that the app chose in
# plugins.WidgetConfig.widgets of its Capacitor configuration. Run it on a Mac, after `npx cap sync ios`.
# Run it again when that choice changes: it then only replaces the widgets.
#
#   ruby node_modules/se-home-widgets/ios/scripts/add_widget_extension.rb \
#     ios/App/App.xcodeproj StockEdge <provisioning profile of the extension>
#
# Needs the xcodeproj gem, which comes with CocoaPods.
require 'json'
require 'pathname'
require 'xcodeproj'

EXTENSION_NAME = 'StockEdgeWidgets'.freeze
APP_GROUP = 'group.in.stockedge.app'.freeze
APP_GROUPS_KEY = 'com.apple.security.application-groups'.freeze

project_path, app_name, profile = ARGV
abort 'Usage: add_widget_extension.rb <App.xcodeproj> <app target> [provisioning profile]' unless app_name

project = Xcodeproj::Project.open(project_path)
app = project.targets.find { |target| target.name == app_name }
abort "No target #{app_name} in #{project_path}" unless app

project_dir = Pathname.new(File.expand_path(project_path)).dirname
ios_dir = Pathname.new(File.expand_path('..', __dir__))
relative = ->(path) { Pathname.new(path).relative_path_from(project_dir).to_s }

available_widgets = ios_dir.join('widgets').children.select(&:directory?).map { |dir| dir.basename.to_s }.sort
config_path = project_dir.join('App', 'capacitor.config.json')
abort "No #{config_path}. Run `npx cap sync ios` first" unless config_path.exist?
widgets = JSON.parse(config_path.read).dig('plugins', 'WidgetConfig', 'widgets') || available_widgets
unknown_widgets = widgets - available_widgets
abort "Unknown widgets: #{unknown_widgets.join(', ')}. Available: #{available_widgets.join(', ')}" if unknown_widgets.any?
abort 'plugins.WidgetConfig.widgets is empty, so the app needs no widget extension' if widgets.empty?

# The sources stay in node_modules, so a plugin update also updates the widgets.
source_dirs = [ios_dir.join('WidgetExtension'), ios_dir.join('Shared')] +
              widgets.map { |widget| ios_dir.join('widgets', widget) }
sources = source_dirs.flat_map { |dir| Dir[dir.join('*.swift').to_s].sort }
conditions = (['$(inherited)'] + widgets.map { |widget| "WIDGET_#{widget.upcase}" }).join(' ')

add_widgets = lambda do |target|
  target.source_build_phase.clear
  group = project.main_group[EXTENSION_NAME] || project.main_group.new_group(EXTENSION_NAME)
  group.clear
  target.add_file_references(sources.map { |path| group.new_file(relative.call(path)) })
  target.build_configurations.each do |config|
    config.build_settings['SWIFT_ACTIVE_COMPILATION_CONDITIONS'] = conditions
  end
end

existing = project.targets.find { |target| target.name == EXTENSION_NAME }
if existing
  add_widgets.call(existing)
  project.save
  puts "#{EXTENSION_NAME} now has: #{widgets.join(', ')}"
  exit
end

extension = project.new_target(:app_extension, EXTENSION_NAME, :ios, '16.0', nil, :swift)
add_widgets.call(extension)

# The name under the icon of the app. A name made of build settings would be the one of the extension here.
display_name = lambda do |app_settings|
  info_plist = app_settings['INFOPLIST_FILE']
  name = app_settings['INFOPLIST_KEY_CFBundleDisplayName']
  name ||= Xcodeproj::Plist.read_from_path(project_dir.join(info_plist).to_s)['CFBundleDisplayName'] if info_plist
  name.nil? || name.include?('$(') ? app_name : name
end

extension.build_configurations.each do |config|
  app_settings = app.build_configurations.find { |c| c.name == config.name }.build_settings
  settings = config.build_settings
  settings['PRODUCT_NAME'] = '$(TARGET_NAME)'
  settings['WIDGETS_APP_NAME'] = display_name.call(app_settings)
  settings['PRODUCT_BUNDLE_IDENTIFIER'] = "#{app_settings['PRODUCT_BUNDLE_IDENTIFIER']}.widgets"
  settings['INFOPLIST_FILE'] = relative.call(ios_dir.join('WidgetExtension', 'Info.plist'))
  settings['CODE_SIGN_ENTITLEMENTS'] = relative.call(ios_dir.join('WidgetExtension', 'WidgetExtension.entitlements'))
  settings['GENERATE_INFOPLIST_FILE'] = 'NO'
  settings['APPLICATION_EXTENSION_API_ONLY'] = 'YES'
  settings['SKIP_INSTALL'] = 'YES'
  settings['SWIFT_VERSION'] = '5.0'
  settings['IPHONEOS_DEPLOYMENT_TARGET'] = '16.0'
  settings['LD_RUNPATH_SEARCH_PATHS'] =
    ['$(inherited)', '@executable_path/Frameworks', '@executable_path/../../Frameworks']
  # Must stay equal to the app's, or App Store Connect complains.
  %w[MARKETING_VERSION CURRENT_PROJECT_VERSION TARGETED_DEVICE_FAMILY CODE_SIGN_STYLE CODE_SIGN_IDENTITY
     CODE_SIGN_IDENTITY[sdk=iphoneos*] DEVELOPMENT_TEAM DEVELOPMENT_TEAM[sdk=iphoneos*]].each do |key|
    settings[key] = app_settings[key] if app_settings.key?(key)
  end
  settings['PROVISIONING_PROFILE_SPECIFIER[sdk=iphoneos*]'] = profile if profile
end

app.add_dependency(extension)
embed = app.new_copy_files_build_phase('Embed Foundation Extensions')
embed.symbol_dst_subfolder_spec = :plug_ins
embed.add_file_reference(extension.product_reference, true)
  .settings = { 'ATTRIBUTES' => ['RemoveHeadersOnCopy'] }

# Both sides need the App Group to share the configuration.
app.build_configurations.map { |c| c.build_settings['CODE_SIGN_ENTITLEMENTS'] }.compact.uniq.each do |file|
  path = project_dir.join(file).to_s
  entitlements = Xcodeproj::Plist.read_from_path(path)
  entitlements[APP_GROUPS_KEY] = (entitlements[APP_GROUPS_KEY] || []) | [APP_GROUP]
  Xcodeproj::Plist.write_to_path(entitlements, path)
end

project.save
puts "Added #{EXTENSION_NAME} with #{widgets.join(', ')} to #{project_path}. Check the signing of both targets in Xcode."

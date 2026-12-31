require 'json'

package = JSON.parse(File.read(File.join(__dir__, 'package.json')))

# Only the part that runs inside the app. The widgets themselves are an app extension, see README.md.
Pod::Spec.new do |s|
  s.name = 'SeHomeWidgets'
  s.version = package['version']
  s.summary = package['description']
  s.license = { :type => 'Proprietary', :file => 'LICENSE' }
  s.homepage = 'https://stockedge.com'
  s.authors = { package['author']['name'] => package['author']['email'] }
  s.source = { :path => '.' }
  s.source_files = 'ios/Shared/**/*.swift', 'ios/Sources/**/*.swift'
  s.ios.deployment_target = '16.0'
  s.dependency 'Capacitor'
  s.swift_version = '5.7'
end

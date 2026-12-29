require "capistrano/scm/plugin"

# Capistrano normally copies source code from Git. We ship a built JAR instead.
class Capistrano::Jar < Capistrano::SCM::Plugin
  def set_defaults
    set_if_empty :jar_dir, "/target"
  end

  def register_hooks
    after "deploy:new_release_path", "jar:create_release"
    before "deploy:check", "jar:check"
    before "deploy:set_current_revision", "jar:set_current_revision"
  end

  def define_tasks
    namespace :jar do
      task :check do
        jar = File.join(fetch(:jar_dir), "readit.jar")
        abort "No JAR to deploy. Run: clojure -T:build jar" unless File.exist?(jar)
      end

      task :create_release do
        on release_roles(:all) do
          execute :mkdir, "-p", release_path
          upload! File.join(fetch(:jar_dir), "readit.jar"), "#{release_path}/readit.jar"
        end
      end

      task :set_current_revision do
        set :current_revision, File.read(File.join(fetch(:jar_dir), "version.txt")).strip
      end
    end
  end
end

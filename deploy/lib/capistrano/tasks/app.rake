namespace :app do
  desc "Restart the app"
  task :restart do
    on roles(:app) do
      execute "readit-app", "restart"
    end
  end

  desc "Wait until the released version answers"
  task :check_health do
    on roles(:app) do
      # REVISION holds the version of each release, so an old one can't pass
      wanted = capture(:cat, current_path.join("REVISION")).strip
      healthy = 30.times.any? do
        sleep 1
        capture(:curl, "-s", "-m", "2", "http://127.0.0.1:8080/health",
                raise_on_non_zero_exit: false).strip == wanted
      end
      unless healthy
        error capture(:tail, "-n", "20", shared_path.join("readit.log"))
        raise "Version #{wanted} is not healthy. To go back: cap local deploy:rollback"
      end
      info "Version #{wanted} is healthy"
    end
  end
end

# Both a deploy and a rollback run deploy:publishing
after "deploy:publishing", "app:restart"
after "app:restart", "app:check_health"

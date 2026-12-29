lock "~> 3.20.1"

set :application, "readit"
set :deploy_to, "/srv/readit"
set :keep_releases, 5
set :revision_log_message, -> { "Deployed #{fetch(:current_revision)} as release #{fetch(:release_timestamp)}" }
set :format_options, log_file: nil

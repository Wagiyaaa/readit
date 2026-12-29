# The stand-in server from compose.yaml
server "server", user: "deploy", roles: %w[app]

set :ssh_options,
    keys: ["/keys/deploy_key"],
    keys_only: true,
    auth_methods: %w[publickey],
    user_known_hosts_file: "/keys/known_hosts",
    verify_host_key: :always,
    # Container IP addresses change, so look the server up by name only
    host_key_alias: "server"

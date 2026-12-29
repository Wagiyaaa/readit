# Runs Capistrano, so nobody has to install Ruby gems on their own machine.
FROM ruby:3.4-slim
# The openssl gem compiles native code
RUN apt-get update \
 && apt-get install -y --no-install-recommends build-essential libssl-dev \
 && rm -rf /var/lib/apt/lists/*
WORKDIR /deploy
COPY Gemfile Gemfile.lock ./
RUN bundle install
ENTRYPOINT ["bundle", "exec", "cap"]

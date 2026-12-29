# Stands in for an Azure VM: Ubuntu with SSH and Java.
FROM ubuntu:24.04
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl openjdk-21-jre-headless openssh-server \
 && rm -rf /var/lib/apt/lists/* /etc/ssh/ssh_host_* \
 && userdel -r ubuntu \
 && useradd --create-home --shell /bin/bash deploy \
 && install -d -o deploy -g deploy /srv/readit \
 && mkdir -p /run/sshd
COPY sshd.conf /etc/ssh/sshd_config.d/00-readit.conf
COPY readit.env /etc/readit.env
COPY readit-app start-server /usr/local/bin/
CMD ["start-server"]

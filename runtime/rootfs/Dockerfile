FROM --platform=$TARGETPLATFORM debian:trixie-slim

ARG DEBIAN_FRONTEND=noninteractive

RUN apt-get update \
 && apt-get install -y --no-install-recommends \
      apt dpkg bash ca-certificates curl wget locales tzdata \
      coreutils findutils grep sed gawk tar gzip xz-utils \
      procps iproute2 iputils-ping netbase passwd util-linux \
      nano less \
 && apt-get clean \
 && rm -rf /var/lib/apt/lists/* /var/cache/apt/archives/*.deb \
 && mkdir -p /dev /proc /sys /run /tmp /root /home \
 && chmod 1777 /tmp \
 && test "$(dpkg --print-architecture)" = "arm64" \
 && printf 'Diona Linux ARM64 Debian userspace\n' > /etc/diona-linux-rootfs

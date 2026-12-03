FROM observaccesibilidad/oaw_maven_bash:latest

RUN apt-get update \
 && apt-get install -y --no-install-recommends git openssl ca-certificates coreutils \
 && rm -rf /var/lib/apt/lists/*

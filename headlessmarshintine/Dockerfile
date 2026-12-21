# Marshintine headless server, built from source.
#
#   docker build -f headlessmarshintine/Dockerfile -t marshintine-server .      (from the repository root)
#   docker run -d --name marshintine -p 48320:48320 -p 127.0.0.1:25580:25580 -v marshintine-data:/data marshintine-server
#
# Or use docker-compose.yml in this folder. Everything the server writes lives in the /data volume.

# ---- build: the game jar and its libraries ----------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY . .
RUN chmod +x gradlew && ./gradlew --no-daemon -q stageServer

# ---- run --------------------------------------------------------------------------------------------------------------
FROM eclipse-temurin:21-jre
LABEL org.opencontainers.image.title="Marshintine server" \
      org.opencontainers.image.description="Headless Marshintine realm server" \
      org.opencontainers.image.source="https://github.com/Edx-X11/a8ee4cfb8b90e6ad239871d5d6f1b9d20f6ae011d32746dc92dd911b8f86f82c-TESTING-PLAYGROUND"
RUN groupadd --system marshintine && useradd --system --gid marshintine --home-dir /data --shell /usr/sbin/nologin marshintine \
 && mkdir -p /data && chown marshintine:marshintine /data
COPY --from=build /src/build/package/headlessmarshintine /opt/marshintine
WORKDIR /opt/marshintine
ENV MARSHINTINE_HOME=/data MARSHINTINE_MEMORY=2G
USER marshintine
VOLUME ["/data"]
# 48320: players (co-op, TCP). 25580: the web control panel (HTTPS); publish it to 127.0.0.1 only.
EXPOSE 48320/tcp 25580/tcp
HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD bash -c '</dev/tcp/127.0.0.1/48320' || exit 1
STOPSIGNAL SIGTERM
# --panel-public: inside the container the panel must listen on all interfaces; the port mapping decides who sees it.
ENTRYPOINT ["sh", "-c", "exec java -Xms512M -Xmx\"$MARSHINTINE_MEMORY\" -Djava.awt.headless=true -cp '/opt/marshintine/lib/*' xyz.etworks.marshintine.MarshintineSafeLauncher --server --panel-public \"$@\"", "--"]
CMD []

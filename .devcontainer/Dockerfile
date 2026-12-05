# Ubuntu 24.04 LTS Dev Container Base (includes git, curl, sudo, and vscode user)
FROM mcr.microsoft.com/devcontainers/base:ubuntu-24.04

ARG MAVEN_VERSION=3.9.9
ARG NODE_MAJOR=22

ENV DEBIAN_FRONTEND=noninteractive

# Install JDK 21, MySQL 8 client CLI, make, and prerequisite utilities
RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        openjdk-21-jdk \
        mysql-client \
        make \
        ca-certificates \
        curl \
        gnupg \
        openssl \
    && ln -s "/usr/lib/jvm/java-21-openjdk-$(dpkg --print-architecture)" /usr/lib/jvm/java-21 \
    && rm -rf /var/lib/apt/lists/*

# Install Apache Maven 3.9+
RUN curl -fsSL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
        -o /tmp/apache-maven.tar.gz \
    && mkdir -p /opt/maven \
    && tar -xzf /tmp/apache-maven.tar.gz -C /opt/maven --strip-components=1 \
    && ln -s /opt/maven/bin/mvn /usr/local/bin/mvn \
    && rm -f /tmp/apache-maven.tar.gz

# Install Node.js LTS (22.x) and npm for React + Vite frontend tooling
RUN mkdir -p /etc/apt/keyrings \
    && curl -fsSL https://deb.nodesource.com/gpgkey/nodesource-repo.gpg.key \
        | gpg --dearmor -o /etc/apt/keyrings/nodesource.gpg \
    && echo "deb [signed-by=/etc/apt/keyrings/nodesource.gpg] https://deb.nodesource.com/node_${NODE_MAJOR}.x nodistro main" \
        > /etc/apt/sources.list.d/nodesource.list \
    && apt-get update \
    && apt-get install -y --no-install-recommends nodejs \
    && rm -rf /var/lib/apt/lists/*

ENV JAVA_HOME=/usr/lib/jvm/java-21
ENV MAVEN_HOME=/opt/maven
ENV PATH="${JAVA_HOME}/bin:${MAVEN_HOME}/bin:${PATH}"

# Ensure Maven cache directory is owned by the non-root vscode user
RUN mkdir -p /home/vscode/.m2 \
    && chown -R vscode:vscode /home/vscode/.m2

USER vscode

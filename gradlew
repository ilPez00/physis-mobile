#!/usr/bin/env sh
set -e
APP_HOME=$(dirname "$0")
exec /usr/lib/jvm/temurin-17-jdk-amd64/bin/java \
  -Xmx2048m \
  -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" \
  org.gradle.wrapper.GradleWrapperMain "$@"

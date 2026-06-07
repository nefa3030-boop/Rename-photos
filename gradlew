#!/bin/sh
##############################################################################
# Gradle wrapper script - compatible with Gradle 8.x
##############################################################################

set -e

GRADLE_VERSION="8.2"
GRADLE_DIST_URL="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"

APP_HOME=$(cd "$(dirname "$0")" && pwd)
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
WRAPPER_PROPS="$APP_HOME/gradle/wrapper/gradle-wrapper.properties"

# اگر wrapper.jar وجود نداشت، با curl دانلود کن
if [ ! -f "$WRAPPER_JAR" ] || [ $(wc -c < "$WRAPPER_JAR") -lt 1000 ]; then
    echo "Downloading gradle-wrapper.jar..."
    WRAPPER_URL="https://github.com/gradle/gradle/raw/v${GRADLE_VERSION}.0/gradle/wrapper/gradle-wrapper.jar"
    curl -sL "$WRAPPER_URL" -o "$WRAPPER_JAR" || \
    curl -sL "https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar" -o "$WRAPPER_JAR"
fi

exec java -classpath "$WRAPPER_JAR" \
    -Dwrapper.script="$0" \
    -Dwrapper.properties="$WRAPPER_PROPS" \
    org.gradle.wrapper.GradleWrapperMain "$@"

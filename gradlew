#!/bin/sh

# SleepLock Gradle wrapper launcher (standard Gradle script).
# If gradle-wrapper.jar is missing, run: gradle wrapper   (or open in Android Studio).

# --- begin standard gradlew ---
APP_BASE_NAME=`basename "$0"`
APP_HOME=`dirname "$0"`

if [ ! -f "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" ]; then
  echo "gradle/wrapper/gradle-wrapper.jar missing. Run 'gradle wrapper' or open the project in Android Studio once." >&2
  exit 1
fi

exec "$JAVA_HOME/bin/java" -classpath "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
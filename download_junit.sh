#!/bin/bash

# Create lib directory for JUnit jars
mkdir -p lib

echo "Downloading JUnit 5 jars..."

# Download JUnit Platform Console Standalone (contains all necessary JUnit 5 dependencies)
curl -L "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.9.3/junit-platform-console-standalone-1.9.3.jar" -o lib/junit-platform-console-standalone-1.9.3.jar

if [ $? -eq 0 ]; then
    echo "JUnit downloaded successfully to lib/ directory"
else
    echo "Failed to download JUnit"
    exit 1
fi

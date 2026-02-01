#!/bin/bash

# Set Java path for macOS Homebrew installation
export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"

# Check if JUnit jar exists
if [ ! -f "lib/junit-platform-console-standalone-1.9.3.jar" ]; then
    echo "JUnit not found. Running download script..."
    ./download_junit.sh
fi

echo "Compiling test classes..."

# Compile main source first
find src/main/java -name "*.java" > sources.txt
mkdir -p bin
javac -d bin @sources.txt
rm sources.txt

# Compile test source
find src/test/java -name "*.java" > test_sources.txt
mkdir -p test-bin
javac -cp "bin:lib/junit-platform-console-standalone-1.9.3.jar" -d test-bin @test_sources.txt
rm test_sources.txt

if [ $? -eq 0 ]; then
    echo "Test compilation successful!"
    echo "Running tests..."
    java -jar lib/junit-platform-console-standalone-1.9.3.jar \
        --class-path bin:test-bin \
        --scan-class-path
else
    echo "Test compilation failed!"
    exit 1
fi

#!/bin/bash
# MiniRedis 编译和运行脚本
# 需要: Java 17+, Maven 3.8+

set -e

echo "=== MiniRedis Build Script ==="

# 检查Java版本
if ! command -v java &> /dev/null; then
    echo "Error: Java not found. Please install Java 17+"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | head -1 | cut -d'"' -f2 | cut -d'.' -f1)
if [ "$JAVA_VERSION" -lt 17 ]; then
    echo "Error: Java 17+ required, found Java $JAVA_VERSION"
    exit 1
fi
echo "Java version: $JAVA_VERSION ✓"

# 检查Maven
if command -v mvn &> /dev/null; then
    MVN=mvn
elif [ -f "./mvnw" ]; then
    MVN=./mvnw
else
    echo "Error: Maven not found. Install Maven or use './mvnw'"
    exit 1
fi

echo "Using: $MVN"

# 编译
echo ""
echo "=== Compiling ==="
$MVN clean package -DskipTests -q

echo "Build successful ✓"
echo ""

# 运行
echo "=== Starting MiniRedis Server ==="
echo "Listening on port 6379..."
echo "Connect with: redis-cli -p 6379"
echo "Press Ctrl+C to stop"
echo ""

java -jar miniredis-server/target/miniredis-server-1.0.0-SNAPSHOT.jar "$@"

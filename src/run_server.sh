#!/bin/bash
echo "Compiling..."
javac -d out $(find . -name "*.java")

echo "Starting Chat Server..."
java -cp out server.ChatServer

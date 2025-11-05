#!/bin/bash

# Use the first argument as the host, or default to localhost
HOST=${1:-localhost}

echo "Starting Chat Client connecting to $HOST..."
java -cp out -Dclient.host=$HOST client.ChatClient
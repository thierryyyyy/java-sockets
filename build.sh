#!/bin/bash
mkdir -p bin
javac -d bin -cp "lib/*" src/common/*.java src/server/*.java src/client/*.java
echo "Compilation terminée."

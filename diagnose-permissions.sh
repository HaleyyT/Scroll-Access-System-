#!/bin/bash
# Permission diagnostics script for Jenkins environment

echo "=== Environment Information ==="
echo "Current user: $(whoami)"
echo "Current directory: $(pwd)"
echo "Java version: $(java -version 2>&1 | head -n 1)"
echo ""

echo "=== Directory Permissions ==="
echo "Current directory permissions:"
ls -la $(pwd) | head -n 5
echo ""

echo "Parent directory permissions:"
ls -la $(dirname $(pwd)) | grep $(basename $(pwd))
echo ""

echo "=== Testing File Operations ==="
TEST_DIR="test-permissions-$(date +%s)"
TEST_FILE="$TEST_DIR/test.file"
TEST_SUBDIR="$TEST_DIR/subdir"

echo "Attempting to create test directory: $TEST_DIR"
if mkdir "$TEST_DIR"; then
    echo "✓ Successfully created directory"
    echo "  Permissions: $(ls -ld $TEST_DIR)"
    
    echo "Attempting to create test file: $TEST_FILE"
    if touch "$TEST_FILE"; then
        echo "✓ Successfully created file"
        echo "  Permissions: $(ls -l $TEST_FILE)"
        
        echo "Attempting to write to file..."
        if echo "test content" > "$TEST_FILE"; then
            echo "✓ Successfully wrote to file"
        else
            echo "✗ Failed to write to file (exit code: $?)"
        fi
        
        echo "Attempting to delete file..."
        if rm "$TEST_FILE"; then
            echo "✓ Successfully deleted file"
        else
            echo "✗ Failed to delete file (exit code: $?)"
        fi
    else
        echo "✗ Failed to create file (exit code: $?)"
    fi
    
    echo "Attempting to create subdirectory: $TEST_SUBDIR"
    if mkdir "$TEST_SUBDIR"; then
        echo "✓ Successfully created subdirectory"
        echo "  Permissions: $(ls -ld $TEST_SUBDIR)"
    else
        echo "✗ Failed to create subdirectory (exit code: $?)"
    fi
    
    echo "Attempting to clean up..."
    if rm -rf "$TEST_DIR"; then
        echo "✓ Successfully cleaned up test directory"
    else
        echo "✗ Failed to clean up (exit code: $?)"
        echo "  Remaining files:"
        ls -la "$TEST_DIR" 2>&1 || echo "  Directory doesn't exist"
    fi
else
    echo "✗ Failed to create directory (exit code: $?)"
fi

echo ""
echo "=== Checking for leftover 'database' directories ==="
if [ -d "database" ]; then
    echo "Found existing 'database' directory!"
    echo "Permissions: $(ls -ld database)"
    echo "Contents:"
    ls -la database
    echo ""
    echo "Attempting to remove it..."
    if rm -rf database; then
        echo "✓ Successfully removed old database directory"
    else
        echo "✗ Failed to remove database directory (exit code: $?)"
    fi
else
    echo "No existing 'database' directory found (good!)"
fi

echo ""
echo "=== umask value ==="
echo "Current umask: $(umask)"
echo ""

echo "=== Disk Space ==="
df -h . | tail -n 1

echo ""
echo "=== SELinux Status (if applicable) ==="
if command -v getenforce &> /dev/null; then
    echo "SELinux status: $(getenforce 2>&1)"
else
    echo "SELinux not installed or not applicable"
fi

echo ""
echo "=== Testing complete ==="


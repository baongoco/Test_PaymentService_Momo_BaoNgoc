#!/bin/bash

# Clean and compile the project
echo "Compiling the project..."
find src/main/java -name "*.java" > sources.txt
mkdir -p bin
javac -d bin @sources.txt
rm sources.txt

if [ $? -eq 0 ]; then
    echo "Compilation successful!"
    echo ""
    echo "To initialize sample data, run:"
    echo "  java -cp bin com.momo.billpayment.util.DataInitializer"
    echo ""
    echo "To run the application, use:"
    echo "  java -cp bin com.momo.billpayment.BillPaymentApp <command> [args...]"
    echo ""
    echo "Example:"
    echo "  java -cp bin com.momo.billpayment.BillPaymentApp CASH_IN 1000000"
else
    echo "Compilation failed!"
    exit 1
fi

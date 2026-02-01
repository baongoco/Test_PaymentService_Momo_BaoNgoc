#!/bin/bash

# Simple wrapper script to run the application
export PATH="/opt/homebrew/opt/openjdk@17/bin:$PATH"

if [ ! -d "bin" ]; then
    echo "Application not compiled. Running compile.sh..."
    ./compile.sh
fi

java -cp bin com.momo.billpayment.BillPaymentApp "$@"

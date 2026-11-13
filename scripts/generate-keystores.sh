#!/usr/bin/env bash
# Generates the local JKS keystores plus an env file with random passwords. Output is gitignored.
set -euo pipefail

DIR="${1:-config/keystores}"
if [ -e "$DIR/keystores.env" ]; then
  echo "$DIR already has keystores; delete the folder to regenerate" >&2
  exit 1
fi
mkdir -p "$DIR"

password() { head -c 18 /dev/urandom | base64 | tr -d '/+='; }
MOCK_STORE=$(password); MOCK_KEY=$(password)
TRUST_STORE=$(password)

genkey() { # file alias storepass keypass dname [extension]
  keytool -genkeypair -alias "$2" -keyalg RSA -keysize 2048 -validity 365 -dname "$5" \
    -storetype JKS -keystore "$DIR/$1" -storepass "$3" -keypass "$4" ${6:+-ext "$6"} 2>/dev/null
}

genkey payment-mock-tls.jks payment-mock "$MOCK_STORE" "$MOCK_KEY" "CN=localhost" "SAN=dns:localhost,ip:127.0.0.1"

# The backend trusts the payment mock's certificate.
keytool -exportcert -rfc -alias payment-mock -keystore "$DIR/payment-mock-tls.jks" -storepass "$MOCK_STORE" \
  -file "$DIR/payment-mock.crt" 2>/dev/null
keytool -importcert -noprompt -alias payment-mock -file "$DIR/payment-mock.crt" \
  -storetype JKS -keystore "$DIR/ticketdrop-truststore.jks" -storepass "$TRUST_STORE" 2>/dev/null

ABS=$(cd "$DIR" && pwd)
cat > "$DIR/keystores.env" <<EOF
export PAYMENT_MOCK_KEYSTORE_PATH=$ABS/payment-mock-tls.jks
export PAYMENT_MOCK_KEYSTORE_PASSWORD=$MOCK_STORE
export PAYMENT_MOCK_KEY_PASSWORD=$MOCK_KEY
export TRUSTSTORE_PATH=$ABS/ticketdrop-truststore.jks
export TRUSTSTORE_PASSWORD=$TRUST_STORE
EOF
chmod 600 "$DIR"/*

echo "Keystores written to $ABS"
echo "Load them with: source $DIR/keystores.env"

# Test signer keystores

`signer1.p12` and `signer2.p12` are throwaway PKCS#12 keystores used only by
`ApkSignatureTest` to sign tiny synthetic APKs with two different keys. Both
use the password `tartine` and the alias `signer`; the certificates are
self-signed RSA-2048 test certificates. They are not trusted anywhere and
must never be used to sign a real APK.

Regenerate with the JDK's `keytool` (change the signer number as needed):

```sh
keytool -genkeypair -alias signer -keyalg RSA -keysize 2048 \
  -validity 10000 -dname "CN=Tartine Test Signer 1" \
  -storetype PKCS12 -keystore signer1.p12 \
  -storepass tartine -keypass tartine -noprompt
```

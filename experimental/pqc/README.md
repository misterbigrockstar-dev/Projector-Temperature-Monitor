# PTM update metadata v2  -  experimental policy

Status: prototype, not connected to the released updater. No production key or APK changes. The existing update.json stays unchanged.

## Exact signed payload

Both detached signatures cover the same ASCII bytes: nine lines, each terminated by LF (including the last line), in this order:

1. PTM-UPDATE-V2
2. pro.cybernetic.projectortemperaturemonitor
3. alpha
4. Android versionCode (canonical decimal)
5. versionName (numeric major.minor.patch-alpha)
6. APK byte length (canonical decimal, 1..33554432)
7. SHA-256 APK (64 lowercase hex characters)
8. issuedAt (Unix seconds, UTC)
9. expiresAt (Unix seconds, UTC)

Prototype signature slots: RSA-3072 (384 bytes) and pure ML-DSA-87 (4627 bytes). Proposed RSA algorithm SHA256withRSA, ML-DSA context empty; pin separate public keys in a trusted configuration, not metadata. Both must verify before payload parsing. The algorithm suite and channel are fixed; no negotiation or silent fallback. Maximum lifetime: seven days. This is a draft protocol, not a released format.

## Remaining integration

- Implement and test cryptographic verifiers with independently pinned public keys, actual signatures over this exact payload and an explicit provider; Android API 23+ compatibility must be established.
- Add an atomic bounded transport envelope, signed release notes or clearly label notes as unauthenticated, and persist the highest accepted versionCode and APK digest. Reject inconsistent reuse of a versionCode. Current prototype only accepts caller-supplied high-water code; it does not persist it.
- Recheck expiry, metadata state and APK identity immediately before passing to Android's installer. Define policy for invalid device clocks, interrupted updates, and trusted key rotation/epoch migration. Reject all v1 fallback after activation of v2. Keep the existing system package-signature verification.
- Complete official v3.2 APK signing/lineage tests separately, with temporary keys. Do not treat metadata signatures as APK v3.2.
- Release only after independent review and device acceptance. Do not publish private keys or change the public update feed during tests.

## Reproduce policy and library verification

Run python3 experimental/pqc/test-manifest.py in the dedicated Linux build environment. The script compiles Java 8 source with JDK 17; the policy tests use mock signature callbacks. The NIST test uses public ML-DSA-87 verification vectors (group 5, external pure, including supplied contexts) from ACVP-Server. It checks the source hashes and the previously verified Bouncy Castle 1.87 JAR before running. The public-vector test uses published signatures. The independent dual-signature test generates fresh in-memory test keys, signs a sample manifest, and checks both signatures using explicit Bouncy Castle 1.87 provider instances and trusted public-key inputs. No production key is accessed.

Results on 2026-12-15: 29 policy assertions; 15 public verification vectors (3 accepted and 12 rejected as expected). This is not a FIPS validation, an Android runtime test, a real signed PTM metadata test, or a hybrid APK signature test.

## Host-side dual-signature verification (2026-12-15)

PinnedManifestVerifier.java decodes trusted RSA-3072 and ML-DSA-87 public keys (DER SubjectPublicKeyInfo), checks the key types and parameters, and supplies both real verifiers to the existing policy. Trust provisioning is intentionally outside this prototype. PinnedManifestVerifierTest.java uses fresh, temporary in-memory test keys only. 13 assertions passed: successful verification, tampered payload and signatures, missing signatures, expiry, version rollback, different keys and invalid key types. This does not certify FIPS, prove Android compatibility, or implement APK v3.2. The released updater and keys are unchanged.

## Stateful verification and Android storage adapter (2026-12-15)

VerifiedUpdateGate tracks the highest authenticated versionCode, release identity (versionName, APK length and SHA-256), exact manifest SHA-256, issue time and last observed accepted clock. A later manifest must not roll back this state or reuse an accepted code for a different APK. A refresh with changed signed bytes requires a later issue time. At the APK gate, both signatures and the accepted manifest digest are verified again, and the complete input stream must match the signed length and digest. An unsuccessful state commit rejects the operation.

UpdateStateCodec serializes a single bounded canonical record. PreferenceUpdateStateStore is an experimental Android SharedPreferences adapter that uses synchronous commit and rejects malformed records or failed commits. It has been compiled against Android API 35 and tested using a simulated SharedPreferences interface on the Linux host, not on Android hardware. The gate and store must be singletons in the app process, and the preferences must be app-private and excluded from backup/restore. State is not authenticated against a compromised device and cannot prevent rollback after app data is erased or a stale backup is restored. The clock floor is not a trusted external clock.

Results: 23 gate assertions using ephemeral signing keys and 21 codec/simulated storage assertions passed. The previous 57 policy, vector and cryptography assertions remain separate. This does not yet wire the gate into Updater.java, establish the final trust pins, or hand the exact verified bytes to the Android installer. Production integration must ensure the installed bytes are the same bytes verified, check the package identity and signing lineage, recheck expiry at installation and test Android persistence and restore behavior. The public update feed, production signing keys and APK remain unchanged.

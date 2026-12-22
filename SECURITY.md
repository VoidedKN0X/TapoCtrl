# Security policy

Thank you for helping keep TapoCtrl and its users safe.

## Reporting a problem

**Please don't report security problems in a public issue.** Report them privately instead:

1. Go to the [Security tab](https://github.com/VoidedKN0X/TapoCtrl/security) of this repo.
2. Click **Report a vulnerability** and describe what you found, how to reproduce it, and which version of TapoCtrl you used.

Only the maintainer can see the report. I'll reply as soon as I can, work on a fix, and credit you in the changelog if you'd like.

## Supported versions

Only the latest release gets security fixes. Please update before reporting, and check the [changelog](CHANGELOG.md) to see whether it's already fixed.

## What counts

TapoCtrl has no server and only talks to devices on your own network. So these count:

- Any way for TapoCtrl to connect to an address outside your local network, or to TP-Link's cloud
- Your Tapo email being stored, your password being stored when you didn't turn on "Keep the password for older firmware", or the saved account values being readable by other apps or ending up in backups
- Mistakes in the KLAP, securePassthrough or camera (encrypt_type 3, TPAP/SPAKE2+) implementations that weaken their encryption or let another device on the network pretend to be yours
- A camera connection that accepts a certificate other than the one you confirmed
- A way to make a device install firmware from somewhere other than TP-Link's own update
- Ways around the app lock, or protected screens showing up in screenshots when they shouldn't
- Weaknesses in the app lock PIN
- Anything that lets someone run code or read files they shouldn't

Weaknesses in the Tapo devices or their firmware themselves should go to TP-Link.

## How releases are protected

Every release is built from this repo by GitHub Actions and signed with the same release key. Its SHA-256 certificate fingerprint is:

```
BD:56:98:B5:ED:E9:0C:99:94:60:BF:0A:A2:C7:9A:6E:63:08:B5:E7:65:C7:BC:06:56:C4:90:A7:05:BF:EB:E8
```

The key never meets the build: the job that runs Gradle (and with it every plugin and library) has no secrets and produces an unsigned APK. A separate job that checks out nothing and runs no build code signs that APK, then refuses to pass it on unless it is signed by exactly this certificate and its contents are unchanged.

## Cryptography the devices dictate

Code scanners flag a few places in `tapo/` as "weak cryptography". They are the Tapo devices' own local protocols: the phone has to speak them exactly as the firmware does, or the device doesn't answer. TapoCtrl can't choose stronger ones, and it uses none of them for anything it stores itself (that is AES-256-GCM with an Android Keystore key).

| Where | What the scanner sees | Why it is that way |
| --- | --- | --- |
| `KlapCrypto.kt` | AES-128-CBC | KLAP, the protocol of current plug, bulb and hub firmware: AES-128-CBC with a per-request IV from the session's sequence number. The keys come from a handshake in which both sides prove they know your account; each request carries a SHA-256 signature made with a session key, which the device checks. The device signs every answer the same way, for the request it answers; TapoCtrl checks that signature before it decrypts anything and throws the answer away when it doesn't match (the same check python-kasa 0.13 makes), so an answer changed on the way, replayed from another request or sent by something outside the session is never used. |
| `PassthroughCrypto.kt` | RSA with PKCS#1 v1.5 padding (no OAEP) | securePassthrough, the protocol of older firmware: the device encrypts the session key to a throwaway RSA key the phone makes for that one handshake, with PKCS#1 v1.5. The key pair is never reused or stored. |
| `CameraCrypto.kt`, `CameraStream.kt` | AES-128-CBC | The cameras' secure session (`encrypt_type 3`) and their encrypted video stream on port 8800. The control connection also runs inside HTTPS pinned to the certificate you confirmed. |
| `Spake2p.kt` | AES in ECB mode | Not ECB encryption of data: the single AES block operation that AES-CCM (RFC 3610) is built from, for the cameras' newer TPAP login (SPAKE2+). Android has no AES-CCM of its own on every supported version. |

What limits the damage: TapoCtrl only connects to private addresses on your own network, never to the internet, and stops when a device doesn't prove it knows your account.

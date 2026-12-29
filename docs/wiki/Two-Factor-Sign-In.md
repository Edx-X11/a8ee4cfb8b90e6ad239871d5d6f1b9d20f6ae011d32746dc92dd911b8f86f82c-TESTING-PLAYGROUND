# Two-Factor Sign-In (0.1.215)

MarshLauncher can protect a profile with a second factor: a six-digit code from an authenticator app on your phone. Once it's on, nobody can play as you, export your profile or delete it from this computer without the code, even with the launcher open.

## Turning it on

1. Open **Profile** and choose **Two-factor sign-in...**.
2. Scan the QR code with any authenticator app (TOTP, the standard six-digit kind). If you can't scan it, type in the key shown under it.
3. Enter the code the app shows. That proves the phone and the launcher agree.
4. Save the **ten backup codes** somewhere safe, away from your phone. Each one lets you in once if the phone is lost. They're shown only this once.

## Using it

The launcher asks for a code when you:
- press **Play**,
- **export** a backup,
- **delete** the profile,
- turn two-factor **off** or make **new backup codes**.

A good code keeps the profile open for a minute. Codes change every 30 seconds, and each one works only once. A code from just before or after (a phone clock that's a little off) is accepted. After five wrong codes in a row, the profile is locked for 30 seconds.

## Where it's kept

The secret and the backup codes are stored inside the launcher's encrypted keystore (`keystore.enc`), next to the profile's keys. Backup codes are kept only as hashes. Two-factor travels with an exported `.rbicrate` backup, so a restored profile keeps its protection.

## The QR code

The QR code is drawn by MarshLauncher itself, with no library: byte mode, error correction level M, versions 1 to 10, with all eight masks scored. It holds an `otpauth://` link naming Marshintine and your profile.

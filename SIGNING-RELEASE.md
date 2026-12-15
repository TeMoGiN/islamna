# Islamna release signing

The release build uses the existing Islamna signing identity. Set the path of the
locally staged, owner-only PKCS#12 store in `~/.nadi-signing.properties` with
`signer=release`, `storeFile`, and `keyAlias`. Do not store passwords in that file.
For an authorized release build, set `ISLAMNA_VAULT_PASSWORD_FILE` to the path of
an owner-only temporary file provisioned from the approved password vault. The
same password protects the store and its key entry. Do not put the password on a
command line or commit it. Disable the Gradle configuration cache for this build
and remove the temporary password file immediately after use.

Use `-PskipReleaseSigning` for unsigned local testing. Do not switch the signer to
work around a missing release password: the different signer cannot update the
published app. Verify the release certificate against the installed release line
before publishing a new APK.

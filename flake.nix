{
  description = "HapticTile — Android Quick Settings Tile for toggling Vibration & Haptics";

  inputs = {
    nixpkgs.url = "github:NixOS/nixpkgs/nixos-unstable";
  };

  outputs =
    { nixpkgs, ... }:
    let
      systems = [
        "x86_64-linux"
        "aarch64-linux"
      ];
      forAllSystems = f: nixpkgs.lib.genAttrs systems (system: f system);
    in
    {
      devShells = forAllSystems (
        system:
        let
          pkgs = import nixpkgs {
            inherit system;
            config = {
              allowUnfree = true;
              android_sdk.accept_license = true;
            };
          };

          buildToolsVersion = "35.0.0";

          androidComposition = pkgs.androidenv.composeAndroidPackages {
            buildToolsVersions = [ buildToolsVersion ];
            platformVersions = [ "35" ];
            includeEmulator = false;
            includeSystemImages = false;
            includeNDK = false;
          };

          androidSdk = androidComposition.androidsdk;
          aapt2Path = "${androidSdk}/libexec/android-sdk/build-tools/${buildToolsVersion}/aapt2";
        in
        {
          default = pkgs.mkShell {
            packages = [
              androidSdk
              pkgs.jdk17
              pkgs.gradle
              pkgs.android-tools
            ];

            ANDROID_HOME = "${androidSdk}/libexec/android-sdk";
            ANDROID_SDK_ROOT = "${androidSdk}/libexec/android-sdk";
            JAVA_HOME = "${pkgs.jdk17}";
            GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${aapt2Path}";

            shellHook = ''
              echo "HapticTile Android devShell ready (SDK: $ANDROID_HOME, JDK: $(java -version 2>&1 | head -n1))"
            '';
          };
        }
      );
    };
}

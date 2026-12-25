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

          buildToolsVersion = "37.0.0";

          androidComposition = pkgs.androidenv.composeAndroidPackages {
            buildToolsVersions = [
              "36.0.0"
              buildToolsVersion
            ];
            platformVersions = [ "37.2" ];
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
              pkgs.jdk25
              pkgs.android-tools
              pkgs.curl
              pkgs.python3
            ];

            ANDROID_HOME = "${androidSdk}/libexec/android-sdk";
            ANDROID_SDK_ROOT = "${androidSdk}/libexec/android-sdk";
            JAVA_HOME = "${pkgs.jdk25}";
            GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${aapt2Path} -Dorg.gradle.project.android.sync.suppressAgpWarnings=UNSUPPORTED_PROJECT_OPTION_USE";

            shellHook = ''
              echo "HapticTile Android devShell ready (SDK: $ANDROID_HOME, JDK: $(java -version 2>&1 | head -n1))"
            '';
          };
        }
      );
    };
}

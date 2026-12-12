# Teacher Class Mode

## Current implementation

Teacher Class Mode is available from the Reader top-right menu under **TEACHING → Teacher Class Mode**.

When enabled, it:
- switches the reader to landscape orientation;
- enters immersive full-screen presentation;
- keeps the phone screen awake;
- fits the PDF page to the screen;
- hides the normal reader bars while presenting;
- shows a compact control bar when the PDF page is tapped;
- automatically hides that compact bar after about 4.5 seconds;
- provides Previous, Next, page count, Fit and Exit controls.

## Use with Kindlink screen mirroring

1. Connect/mirror the phone to the TV using Kindlink.
2. Open a PDF in the app.
3. Open the reader menu and choose **Teacher Class Mode**.
4. Tap the PDF once to reveal the compact controls; tap again on the page to hide them.
5. Use **Exit** in the compact bar to leave Teacher Class Mode.

The app controls its own display orientation and reader UI. It cannot guarantee the TV's aspect ratio, mirroring latency, wireless connection quality, or Kindlink's own overlay/settings. Those depend on the phone, TV and mirroring receiver.

## Build verification

The source changes are saved, but Gradle compilation was not verified in this environment because the Gradle 9.8.0 distribution could not be downloaded (DNS/network unavailable). Please build with Android Studio or a working Gradle network before installing on the phone.

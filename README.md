# Kanka Video Manager

![screenshot_prototype](https://user-images.githubusercontent.com/84390410/208550722-85bb1514-7222-443a-a7a8-d4a3e7df9d27.png)

Kanka Video Manager allows you to easily sort or sort out media files. We use this program to quickly view, move and delete surveillance videos - even in Windows.

## Why This Program Exists

When reviewing large collections of surveillance videos, using a standard media player like VLC is inefficient:

**The Problem:**
- You have to manually close the player, find the file in Explorer, delete it, and reopen the player for each video
- Windows prevents deleting files that are in use by the media player
- You lose track of which videos you've already reviewed
- The process is slow and error-prone

**The Solution:**
Kanka Video Manager solves these problems by:
- **Mark for Deletion**: Click "Delete" to mark a video for deletion - the next video starts playing immediately
- **Batch Processing**: Videos are only actually deleted when you click "Process all files in playlist now!"
- **No File Lock Issues**: Since videos are stopped before deletion, Windows doesn't block the operation
- **Progress Tracking**: You can see exactly which videos you've reviewed and marked
- **Efficient Workflow**: Review dozens of videos in the time it used to take to review a few

This makes it ideal for quickly sifting through surveillance footage to decide what to keep and what to delete.

As a base Kanka Video Manager uses vlc / [vlcj](https://github.com/caprica/vlcj) and is developed using Java/JavaFX.

## Features

- **Video Playback**: Play media files with VLCJ
- **Auto-advance at video end** (off by default): Choose Skip, Mark for deletion, or Mark for moving. Existing marks and manual status edits take priority. Playback stops after the last item. File operations still require confirmation.
- **Playlist Management**: Drag and drop files to create playlists
- **Video Metadata**: Display duration and file size for all videos
- **File Operations**: Move or delete videos directly from the playlist
- **Keyboard Shortcuts**: Global shortcuts for quick control
- **Video Border**: Dynamic border color based on playback status (green=playing, red=paused/stopped)
- **Speed Control**: Adjust playback speed
- **Skip Functions**: Skip forward/backward in videos

## Keyboard Shortcuts

- **D** - Delete selected video
- **M** - Move selected video
- **N** - Next video
- **Space** - Play / Pause
- **P** - Previous video
- **S** - Stop playback

## Getting Started

### Prerequisites

- Java 17 or higher (required for running the application)
- VLC Media Player (required for VLCJ - must be installed separately)
- Maven 3.6 or higher (only for building from source)

### Installation

**Option 1: Using the Pre-built JAR (Recommended)**

1. Download the latest JAR from the [Releases](https://github.com/kankadev/Kanka-Video-Manager/releases) page
2. Install Java 17 or higher from https://adoptium.net/
3. Install VLC Media Player (required for video playback)
4. Run the JAR: `java -jar kanka-video-manager-1.0-SNAPSHOT-all.jar`

**Option 2: Building from Source**

1. Clone this repository:
```bash
git clone https://github.com/kankadev/Kanka-Video-Manager.git
```

2. Install VLC Media Player (required for VLCJ)

On Windows, double-click **Kanka Video Manager.cmd** to build and launch the app.
Set `JAVA_HOME` to a JDK (17 or newer) and add Maven's `bin` directory to
`PATH`. You can also set both variables in a local, Git-ignored
`start.local.cmd` next to the launcher. Build output goes to `target\start.log`.

3. Import the project into your IDE (IntelliJ IDEA, Eclipse, etc.)

4. Run the application:
```bash
mvn javafx:run
```

### Building a JAR

To create an executable JAR file:
```bash
mvn package
```

Run the JAR:
```bash
java -jar target/kanka-video-manager-1.0-SNAPSHOT.jar
```

## Development

The project uses Maven for dependency management and JavaFX for the UI. The main controller is `MainController.java` and the FXML layout is in `main_window.fxml`.

## License

This project is licensed under the GNU General Public License v3.0 - see the [LICENSE](LICENSE) file for details.

This license was chosen because the project depends on VLCJ, which is licensed under GPL v3. The GPL v3 license ensures that:
- The software remains free for all users
- Any modifications must also be shared under the same license
- Users have the freedom to study, modify, and distribute the software

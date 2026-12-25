package dev.kanka.kankavideomanager.ui.controller;

import dev.kanka.kankavideomanager.enums.MEDIA_STATUS;
import dev.kanka.kankavideomanager.pojo.KnkMedia;
import dev.kanka.kankavideomanager.service.MediaScannerService;
import dev.kanka.kankavideomanager.settings.SettingsController;
import dev.kanka.kankavideomanager.ui.common.FxController;
import dev.kanka.kankavideomanager.ui.custom.KnkImageView;
import dev.kanka.kankavideomanager.utils.*;
import dev.kanka.kankavideomanager.constants.Constants;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ObservableSet;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;
import javafx.scene.input.*;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.geometry.Insets;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import uk.co.caprica.vlcj.factory.MediaPlayerFactory;
import uk.co.caprica.vlcj.javafx.videosurface.ImageViewVideoSurface;
import uk.co.caprica.vlcj.javafx.view.ResizableImageView;
import uk.co.caprica.vlcj.media.InfoApi;
import uk.co.caprica.vlcj.media.MediaRef;
import uk.co.caprica.vlcj.player.base.MediaPlayer;
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter;
import uk.co.caprica.vlcj.player.base.State;
import uk.co.caprica.vlcj.player.embedded.EmbeddedMediaPlayer;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.kordamp.ikonli.fontawesome5.FontAwesomeRegular.PAUSE_CIRCLE;
import static org.kordamp.ikonli.fontawesome5.FontAwesomeRegular.PLAY_CIRCLE;
import static org.kordamp.ikonli.materialdesign2.MaterialDesignD.DELETE;
import static org.kordamp.ikonli.materialdesign2.MaterialDesignF.FILE_MOVE;
import static org.kordamp.ikonli.materialdesign2.MaterialDesignP.PLAYLIST_CHECK;
import static org.kordamp.ikonli.materialdesign2.MaterialDesignP.PLAYLIST_REMOVE;
import static org.kordamp.ikonli.materialdesign2.MaterialDesignS.*;
import static org.kordamp.ikonli.materialdesign2.MaterialDesignV.VOLUME_HIGH;

public class MainController extends FxController {

    private static final Logger LOGGER = LogManager.getLogger();

    private static MainController instance;

    // declare player stuff
    private MediaPlayerFactory mediaPlayerFactory;
    private EmbeddedMediaPlayer embeddedMediaPlayer;
    private static KnkMedia currentPlayingMedia;
    private volatile long playbackId;
    private boolean statusEdited;

    private enum EndAction {
        SKIP("Skip"), DELETE("Mark for deletion"), MOVE("Mark for moving");

        private final String label;

        EndAction(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }
    /**
     * Index of the currently playing media in the playlist.
     * Used to determine if the current media is the first or last in the list
     * to disable previous or next buttons accordingly.
     */
    private final SimpleIntegerProperty currentPlayingIndex = new SimpleIntegerProperty();
    private final List<KnkMedia> toBeDeletedList = new ArrayList<>();
    private final List<KnkMedia> toBeMovedList = new ArrayList<>();

    // declare controls stuff
    private List<Button> controlButtons;
    private List<Button> playListButtons;
    private final FontIcon pauseIcon = new FontIcon(PAUSE_CIRCLE);
    private final FontIcon playIcon = new FontIcon(PLAY_CIRCLE);

    private final SimpleIntegerProperty deletedFilesCount = new SimpleIntegerProperty();
    private final SimpleLongProperty deletedFilesSize = new SimpleLongProperty();
    private final SimpleIntegerProperty movedFilesCount = new SimpleIntegerProperty();

    private final SettingsController settingsController = new SettingsController();


    @FXML
    BorderPane borderPane;

    @FXML
    MenuItem settingsMenuItem, aboutMenuItem, closeMenuItem, keyboardShortcutsMenuItem;

    @FXML
    Slider timeSlider, volumeSlider, speedSlider;

    @FXML
    Button playPauseBtn, stopBtn, previousBtn, nextBtn, skipBackwardBtn, skipForwardBtn, deleteBtn, moveBtn;

    @FXML
    CheckBox autoAdvance;

    @FXML
    ComboBox<EndAction> endAction;

    @FXML
    TableView<KnkMedia> playList;

    @FXML
    TableColumn<KnkMedia, String> statusColumn, pathNameColumn, fileSizeColumn;

    @FXML
    TableColumn<KnkMedia, Long> durationColumn;

    @FXML
    Label countFilesLabel, volumeIcon, volumeLabel, speedLabel, deletedFilesLabel, movedFilesLabel, timeLabel;

    @FXML
    Button emptyPlaylistBtn, processAllFilesBtn;

    @FXML
    ImageView logoImageView;

    @FXML
    Hyperlink kankaLink;





    /**
     * @return MainController singleton instance
     */
    public static MainController getInstance() {
        if (MainController.instance == null) {
            MainController.instance = new MainController();
        }
        return MainController.instance;
    }

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        controlButtons = FXCollections.observableArrayList(playPauseBtn, stopBtn, previousBtn, nextBtn, skipBackwardBtn, skipForwardBtn,
                deleteBtn, moveBtn);
        playListButtons = FXCollections.observableArrayList(emptyPlaylistBtn, processAllFilesBtn);

        endAction.getItems().setAll(EndAction.values());
        endAction.setValue(EndAction.SKIP);
        endAction.disableProperty().bind(autoAdvance.selectedProperty().not());
        initPlayer();
        initSpeedSlider();
        initControlButtons();
        initPlayList();
        initPlayListButtons();
        initDragDropListener();
        initStatistics();
        initLogo();

        settingsMenuItem.setOnAction(event -> settingsController.preferencesFx.show(true));
        closeMenuItem.setOnAction(event -> Platform.exit());
        
        if (keyboardShortcutsMenuItem != null) {
            keyboardShortcutsMenuItem.setOnAction(event -> {
                LOGGER.debug("Keyboard shortcuts menu item clicked");
                showKeyboardShortcutsDialog();
            });
        } else {
            LOGGER.error("keyboardShortcutsMenuItem is null - FXML injection failed");
        }

        // Initialize keyboard shortcuts after scene is ready
        Platform.runLater(this::initKeyboardShortcuts);

    }

    /**
     * setup player and its listeners
     */
    private void initPlayer() {
        this.mediaPlayerFactory = new MediaPlayerFactory();
        this.embeddedMediaPlayer = mediaPlayerFactory.mediaPlayers().newEmbeddedMediaPlayer();

        this.embeddedMediaPlayer.events().addMediaPlayerEventListener(new MediaPlayerEventAdapter() {
            @Override
            public void mediaChanged(MediaPlayer mediaPlayer, MediaRef media) {
                LOGGER.debug("mediaChanged");

                timeSlider.setMin(0);
                timeSlider.setMax(0);
                timeSlider.setValue(0);

                if (media != null) {
                    long duration = mediaPlayer.media().info().duration();
                    if (duration > 0) {
                        timeSlider.setMax(duration);
                        timeSlider.setMajorTickUnit(duration / Constants.TIME_SLIDER_TICKS);
                        currentPlayingMedia.setDuration(duration);
                    }
                    updateTimeLabel(0, duration);
                } else {
                    updateTimeLabel(0, 0);
                }

            }

            @Override
            public void playing(MediaPlayer mediaPlayer) {
                LOGGER.debug("playing");

                InfoApi info = mediaPlayer.media().info();
                if (info != null) {
                    long duration = info.duration();
                    timeSlider.setMax(duration);
                    timeSlider.setMajorTickUnit(duration / Constants.TIME_SLIDER_TICKS);

                    Platform.runLater(() -> {
                        playPauseBtn.setText("Pause");
                        playPauseBtn.setGraphic(pauseIcon);
                        currentPlayingMedia.setDuration(duration);
                        borderPane.getCenter().getStyleClass().removeAll("videoFrame-paused", "videoFrame-stopped");
                        borderPane.getCenter().getStyleClass().add("videoFrame-playing");
                    });
                    updateTimeLabel(0, duration);
                }

            }

            @Override
            public void paused(MediaPlayer mediaPlayer) {
                LOGGER.debug("paused");

                Platform.runLater(() -> {
                    playPauseBtn.setText("Play");
                    playPauseBtn.setGraphic(playIcon);
                    borderPane.getCenter().getStyleClass().removeAll("videoFrame-playing", "videoFrame-stopped");
                    borderPane.getCenter().getStyleClass().add("videoFrame-paused");
                });
            }

            @Override
            public void stopped(MediaPlayer mediaPlayer) {
                LOGGER.debug("stopped");

                Platform.runLater(() -> {
                    // timeSlider.setValue(0);
                    borderPane.getCenter().getStyleClass().removeAll("videoFrame-playing", "videoFrame-paused");
                    borderPane.getCenter().getStyleClass().add("videoFrame-stopped");
                });
            }

            @Override
            public void finished(MediaPlayer mediaPlayer) {
                long finishedId = playbackId;
                LOGGER.debug("finished");

                Platform.runLater(() -> {
                    // A manual stop or track change can precede this queued VLC event.
                    if (finishedId != playbackId || mediaPlayer.status().state() != State.ENDED) {
                        return;
                    }
                    playbackId++;
                    playPauseBtn.setText("Play");
                    playPauseBtn.setGraphic(playIcon);
                    timeSlider.setValue(timeSlider.getMax());
                    borderPane.getCenter().getStyleClass().removeAll("videoFrame-playing", "videoFrame-paused");
                    borderPane.getCenter().getStyleClass().add("videoFrame-stopped");
                    if (autoAdvance.isSelected()) {
                        advanceAtVideoEnd();
                    }
                });
            }

            @Override
            public void timeChanged(MediaPlayer mediaPlayer, long newTime) {
                Platform.runLater(() -> {
                    if (!timeSlider.isValueChanging()) {
                        timeSlider.setValue(newTime);
                    }
                    long duration = (long) timeSlider.getMax();
                    updateTimeLabel(newTime, duration);
                });
            }

            @Override
            public void volumeChanged(MediaPlayer mediaPlayer, float volume) {
                LOGGER.debug("volumeChanged: {}", volume);
            }

            @Override
            public void positionChanged(MediaPlayer mediaPlayer, float newPosition) {
                LOGGER.debug("positionChanged: {}", newPosition);

                Platform.runLater(() -> {
                    if (!timeSlider.isValueChanging()) {
                        timeSlider.setValue(newPosition * timeSlider.getMax());
                    }
                    long duration = (long) timeSlider.getMax();
                    updateTimeLabel(Math.round(newPosition * duration), duration);
                });
            }
        });

        borderPane.widthProperty().addListener((observableValue, oldValue, newValue) -> {
            // If you need to know about resizes
            LOGGER.debug("borderPane's width: {}", newValue);
        });

        borderPane.heightProperty().addListener((observableValue, oldValue, newValue) -> {
            // If you need to know about resizes
            LOGGER.debug("borderPane's height: {}", newValue);
        });

        KnkImageView videoImageView = new KnkImageView();
        ResizableImageView resizableImageView = new ResizableImageView(videoImageView);
        videoImageView.setPreserveRatio(true);
        this.embeddedMediaPlayer.videoSurface().set(new ImageViewVideoSurface(videoImageView));
        resizableImageView.getStyleClass().add("knkImageView");

        borderPane.setCenter(resizableImageView);
        borderPane.getCenter().getStyleClass().add("videoFrame");

        timeSlider.setOnMouseClicked(event -> {
            if (embeddedMediaPlayer != null && embeddedMediaPlayer.media().info() != null) {
                double pos = event.getX() / timeSlider.getWidth();
                embeddedMediaPlayer.controls().setTime((long) (pos * embeddedMediaPlayer.media().info().duration()));
            }
        });
    }

    private String formatTime(long millis) {
        long totalSeconds = millis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    private void updateTimeLabel(long currentTime, long duration) {
        Platform.runLater(() -> {
            timeLabel.setText(formatTime(currentTime) + " / " + formatTime(duration));
        });
    }

    /**
     * init speed/rate GUI controls
     */
    private void initSpeedSlider() {
        speedLabel.textProperty().bind(Bindings.format("%.2fx", speedSlider.valueProperty()));
        speedSlider.valueProperty().addListener((observable, oldValue, newValue) -> {
            embeddedMediaPlayer.controls().setRate(newValue.floatValue());

            float rate = embeddedMediaPlayer.status().rate();
            LOGGER.debug("Current speed/rate: {}", rate);
        });
        speedSlider.setOnMouseClicked(event -> {
            if (event.getButton().equals(MouseButton.PRIMARY)) {
                if (event.getClickCount() == Constants.DOUBLE_CLICK_COUNT) {
                    speedSlider.setValue(1);
                }
            }
        });
    }

    /**
     * init control buttons and their listeners
     */
    private void initControlButtons() {
        for (Button btn : controlButtons) {
            btn.setDisable(true);
        }

        Platform.runLater(() -> {
            // Play
            playPauseBtn.setText("Play");
            playPauseBtn.setGraphic(new FontIcon(PLAY_CIRCLE));
            playPauseBtn.setOnAction(event -> play());
            playPauseBtn.setMinWidth(Constants.PLAY_PAUSE_BUTTON_MIN_WIDTH);

            // Stop
            stopBtn.setOnAction(event -> stop());
            stopBtn.setGraphic(new FontIcon(STOP_CIRCLE));

            // Previous
            previousBtn.setGraphic(new FontIcon(SKIP_PREVIOUS));
            previousBtn.setOnAction(event -> previous());

            // Next
            nextBtn.setGraphic(new FontIcon(SKIP_NEXT));
            nextBtn.setOnAction(event -> next());

            // Skip buttons
            skipBackwardBtn.setGraphic(new FontIcon(SKIP_BACKWARD));
            skipBackwardBtn.setOnAction(event -> {
                if (embeddedMediaPlayer != null && embeddedMediaPlayer.media().info() != null) {
                    embeddedMediaPlayer.controls().skipTime(embeddedMediaPlayer.media().info().duration() / Constants.SKIP_BACKWARD_PERCENTAGE * -1);
                }
            });
            skipForwardBtn.setGraphic(new FontIcon(SKIP_FORWARD));
            skipForwardBtn.setOnAction(event -> {
                if (embeddedMediaPlayer != null && embeddedMediaPlayer.media().info() != null) {

                    long duration = embeddedMediaPlayer.media().info().duration();
                    int skipForwardBy = settingsController.getSkipForwardBy();
                    long delta = (long) (duration * (skipForwardBy / 100.0));
                    embeddedMediaPlayer.controls().skipTime(delta);
                }
            });

            // Delete Button
            deleteBtn.setGraphic(new FontIcon(DELETE));
            deleteBtn.setOnAction(event -> markMediaForDeletion(currentPlayingMedia));

            // Move button
            moveBtn.setGraphic(new FontIcon(FILE_MOVE));
            moveBtn.setOnAction(event -> markMediaForMoving(currentPlayingMedia));

            // Empty Playlist
            emptyPlaylistBtn.setGraphic(new FontIcon(PLAYLIST_REMOVE));

            // Process all files
            processAllFilesBtn.setGraphic(new FontIcon(PLAYLIST_CHECK));
            processAllFilesBtn.setOnAction(event -> processAllFiles());

            // Volume
            volumeIcon.setGraphic(new FontIcon(VOLUME_HIGH));
            volumeIcon.setText(null);
            volumeLabel.textProperty().bind(Bindings.format("%.0f", volumeSlider.valueProperty()));
            embeddedMediaPlayer.audio().setVolume((int) volumeSlider.getValue() / Constants.MAX_VOLUME);
            volumeSlider.valueProperty()
                    .addListener((observable, oldValue, newValue) -> embeddedMediaPlayer.audio().setVolume(newValue.intValue()));
            volumeSlider.setValue(settingsController.getVolume());
            volumeSlider.setOnMouseClicked(event -> {
                if (event.getButton().equals(MouseButton.PRIMARY)) {
                    if (event.getClickCount() == Constants.DOUBLE_CLICK_COUNT) {
                        volumeSlider.setValue(settingsController.getVolume());
                    }
                }
            });
        });
    }

    private void initPlayList() {
        // MEDIA_STATUS column
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusColumn.setCellFactory(param -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {

                if (status != null && !empty) {
                    final ComboBox<MEDIA_STATUS> comboBox = new ComboBox<>(FXCollections.observableArrayList(MEDIA_STATUS.values()));
                    comboBox.getSelectionModel().select(MEDIA_STATUS.valueOf(status));
                    comboBox.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
                        LOGGER.debug("comboBox selection changed from {} to {}", oldValue, newValue);
                        KnkMedia media = getTableRow().getItem();
                        if (media == currentPlayingMedia) {
                            statusEdited = true;
                        }
                        media.setStatus(newValue);
                    });

                    setGraphic(comboBox);
                } else {
                    setGraphic(null);
                    setText(null);
                }
            }
        });

        // filename column
        pathNameColumn.setCellValueFactory(new PropertyValueFactory<>("pathName"));

        // file size column
        fileSizeColumn.setCellValueFactory(new PropertyValueFactory<>("fileSize"));

        // duration column
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("duration"));
        durationColumn.setCellFactory(param -> new TableCell<>() {
            @Override
            protected void updateItem(Long duration, boolean empty) {
                if (duration != null && !empty) {
                    String durationString = String.format("%02d:%02d:%02d", TimeUnit.MILLISECONDS.toHours(duration),
                            TimeUnit.MILLISECONDS.toMinutes(duration) - TimeUnit.HOURS.toMinutes(TimeUnit.MILLISECONDS.toHours(duration)),
                            TimeUnit.MILLISECONDS.toSeconds(duration)
                                    - TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(duration)));
                    setText(durationString);
                } else {
                    setGraphic(null);
                    setText(null);
                }
            }
        });

        playList.itemsProperty().addListener((observable, oldItems, newItems) -> {
            countFilesLabel.textProperty().bind(Bindings.size(newItems).asString("%s items in playlist"));

            for (Button btn : playListButtons) {
                btn.disableProperty().bind(Bindings.isEmpty(newItems));
            }

            for (Button btn : controlButtons) {
                if (btn == nextBtn) {
                    // TODO
                    btn.disableProperty().bind(
                            Bindings.isEmpty(newItems).or(Bindings.equal(currentPlayingIndexProperty(), playList.getItems().size() - 1)));
                } else if (btn == previousBtn) {
                    btn.disableProperty().bind(Bindings.isEmpty(newItems).or(Bindings.equal(currentPlayingIndex, 0)));
                } else {
                    btn.disableProperty().bind(Bindings.isEmpty(newItems));
                }
            }

        });

        playList.setRowFactory(tableView -> {
            final TableRow<KnkMedia> row = new TableRow<>() {
                @Override
                protected void updateItem(KnkMedia knkMedia, boolean empty) {
                    super.updateItem(knkMedia, empty);

                    getStyleClass().set(1,
                            currentPlayingMedia != null && currentPlayingMedia.equals(knkMedia) ? "current_playing_row" : "");
                }
            };

            final ContextMenu rowMenu = new ContextMenu();
            createMenuItemsForContextMenuInPlayList(row, rowMenu);

            // only display context menu for non-null items
            row.contextMenuProperty()
                    .bind(Bindings.when(Bindings.isNotNull(row.itemProperty())).then(rowMenu).otherwise((ContextMenu) null));

            // play on double click
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && (!row.isEmpty())) {
                    KnkMedia knkMedia = row.getItem();
                    embeddedMediaPlayer.controls().stop();
                    play(knkMedia);
                }
            });

            return row;
        });
    }

    /**
     * Initializes the playlist related buttons.
     */
    private void initPlayListButtons() {
        for (Button btn : playListButtons) {
            btn.setDisable(true);
        }

        emptyPlaylistBtn.setOnAction(event -> emptyPlaylist());
    }

    /**
     * Handles drag and drop of files.
     */
    private void initDragDropListener() {
        playList.setOnDragOver(event -> {
            if (event.getGestureSource() != playList && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
            }
            event.consume();
        });

        playList.setOnDragDropped(event -> {
            Dragboard dragboard = event.getDragboard();

            boolean success = false;

            if (dragboard.hasFiles()) {

                List<File> newFiles = dragboard.getFiles();
                ObservableSet<KnkMedia> knkMedias = FXCollections.observableSet();

                for (File file : newFiles) {
                    if (file.isFile()) {
                        KnkMedia media = new KnkMedia(file.getAbsolutePath());
                        knkMedias.add(media);
                        scanMediaDurationAsync(media);
                    }
                    if (file.isDirectory()) {
                        for (File childFile : Objects.requireNonNull(file.listFiles())) {
                            if (childFile.isFile()) {
                                KnkMedia media = new KnkMedia(childFile.getAbsolutePath());
                                knkMedias.add(media);
                                scanMediaDurationAsync(media);
                            }
                        }
                    }
                }

                knkMedias.addAll(playList.getItems());

                playList.setItems(FXCollections.observableArrayList(knkMedias));
                Collections.sort(playList.getItems());

                success = true;

                LOGGER.debug("Added file(s) to playlist: {}", knkMedias);
            }

            /*
             * let the source know whether the file was successfully transferred and used
             */
            event.setDropCompleted(success);
            event.consume();

            play();
        });
    }

    private void initStatistics() {
        deletedFilesLabel.textProperty()
                .bind(Bindings.createStringBinding(
                        () -> String.format("Deleted files: %d (%s)", deletedFilesCountProperty().get(),
                                FileUtils.humanReadableByteCount(deletedFilesSizeProperty().get(), true)),
                        deletedFilesCountProperty(), deletedFilesSizeProperty()));
    }

    private void initLogo() {
        logoImageView.getStyleClass().add("knkLogo");
        logoImageView.setOnMouseClicked(event -> WebUtil.openKankaWebsite());
        kankaLink.setOnAction(event -> WebUtil.openKankaWebsite());
    }

    /**
     * Handles all files in playlist depending on their status: delete or move
     */
    private void processAllFiles() {
        processAllFiles(null);
    }

    private void processAllFiles(String alertText) {
        refreshMediaStatus();
        stop();

        LOGGER.debug("In toBeDeletedList: " + toBeDeletedList);
        LOGGER.debug("In toBeMovedList: " + toBeMovedList);

        if (!toBeDeletedList.isEmpty() || !toBeMovedList.isEmpty()) {
            Alert alert = AlertUtils.confirm("Process all files", "Are you sure to continue?",
                    (alertText != null && !alertText.isEmpty() ? alertText + "\n\n" : "") + toBeDeletedList.size()
                            + " files will be deleted.\n" + toBeMovedList.size() + " files will be moved.");
            Optional<ButtonType> buttonType = alert.showAndWait();

            if (buttonType.isPresent() && buttonType.get() == ButtonType.OK) {
                for (KnkMedia media : toBeDeletedList) {
                    long length = media.length();
                    if (media.delete()) {
                        deletedFilesCount.set(deletedFilesCount.get() + 1);
                        deletedFilesSize.set(deletedFilesSize.get() + length);
                        Platform.runLater(() -> playList.getItems().remove(media));
                        LOGGER.debug("Deleted: {}", media);
                    } else {
                        LOGGER.error("Couldn't be deleted: {}", media);
                    }
                }

                for (KnkMedia media : toBeMovedList) {
                    // TODO: Move files, show alert if there is no path in the settings... or open file dialog
                    // the settings directly?

                    if (media.exists()) {
                        boolean error = false;

                        try {
                            Path desiredFilePath = new File(settingsController.getMoveDestination() + File.separator + media.getName())
                                    .toPath();
                            Path newFilePath = Files.move(media.toPath(), desiredFilePath);
                            LOGGER.debug(media + " is moved to " + newFilePath);
                        } catch (IOException e) {
                            LOGGER.error("Moving file {} failed. {}", media, e);
                            error = true;
                        }

                        if (!error) {
                            Platform.runLater(() -> {
                                movedFilesCount.set(movedFilesCount.get() + 1);
                                playList.getItems().remove(media);
                                LOGGER.debug("Moved: {}", media);
                            });
                        }
                    }
                }
            }
        }
    }

    private void refreshMediaStatus() {
        toBeDeletedList.clear();
        toBeMovedList.clear();

        for (KnkMedia knkMedia : playList.getItems()) {
            LOGGER.debug(knkMedia);

            String status = knkMedia.getStatus();

            if (status.equals(MEDIA_STATUS.DELETE.getStatus())) {
                toBeDeletedList.add(knkMedia);
            } else if (status.equals(MEDIA_STATUS.MOVE.getStatus())) {
                toBeMovedList.add(knkMedia);
            }
        }
    }

    /**
     * Creates menu items for the context menu for each row in the playlist.
     */
    private void createMenuItemsForContextMenuInPlayList(TableRow<KnkMedia> row, ContextMenu rowMenu) {
        // copy filename to clipboard
        CustomMenuItem copyFileNameMenuItem = createCopyFileNameToClipBoardMenuItem(row);

        // copy absolute path to clipboard
        CustomMenuItem copyFullPathMenuItem = createCopyFullPathToClipBoardMenuItem(row);

        // open in explorer
        MenuItem openExplorerMenuItem = createOpenExplorerMenuItem(row);

        // remove media item from playlist
        CustomMenuItem removeMenuItem = createMenuItem("Removes this file from playlist.", "Remove from playlist",
                event -> removeItem(row.getItem(), false), "removeMenuItem");

        // mark media item to delete from hard drive
        CustomMenuItem deleteMenuItem = createMenuItem("Marks this file to be deleted directly from hard drive.", "Delete",
                event -> markMediaForDeletion(row.getItem(), false), "deleteMenuItem");

        // mark media item to move this file to another destination
        CustomMenuItem moveMenuItem = createMenuItem("Marks this file to be moved to another destination.", "Move",
                event -> markMediaForMoving(row.getItem(), false), "moveMenuItem");

        rowMenu.getItems().addAll(copyFileNameMenuItem, copyFullPathMenuItem, openExplorerMenuItem, removeMenuItem, deleteMenuItem,
                moveMenuItem);
    }

    /**
     * Creates a menu item which copies the file name to the clipboard.
     *
     * @return menu item
     */
    private CustomMenuItem createCopyFileNameToClipBoardMenuItem(TableRow<KnkMedia> row) {
        Label copyLabel = GUIUtil.createLabelWithTooltip("Copy filename to clipboard", "Copy filename");
        CustomMenuItem copyMenuItem = new CustomMenuItem(copyLabel);
        copyMenuItem.getStyleClass().add("copyFilenameMenuItem");
        final Clipboard clipboard = Clipboard.getSystemClipboard();
        final ClipboardContent content = new ClipboardContent();
        copyMenuItem.setOnAction(event -> {
            content.putString(row.getItem().getName());
            clipboard.setContent(content);
        });
        return copyMenuItem;
    }

    /**
     * Creates a menu item which copies the absolute path to the clipboard.
     */
    private CustomMenuItem createCopyFullPathToClipBoardMenuItem(TableRow<KnkMedia> row) {
        Label copyLabel = GUIUtil.createLabelWithTooltip("Copy absolute path to clipboard", "Copy full path");
        CustomMenuItem copyMenuItem = new CustomMenuItem(copyLabel);
        copyMenuItem.getStyleClass().add("copyFullPathMenuItem");
        final Clipboard clipboard = Clipboard.getSystemClipboard();
        final ClipboardContent content = new ClipboardContent();
        copyMenuItem.setOnAction(event -> {
            content.putString(row.getItem().getAbsolutePath());
            clipboard.setContent(content);
        });
        return copyMenuItem;
    }

    private MenuItem createOpenExplorerMenuItem(TableRow<KnkMedia> row) {
        LOGGER.debug("Creating explorer menu item");
        Label label = GUIUtil.createLabelWithTooltip("Open this item in explorer", "Open in explorer");
        CustomMenuItem menuItem = new CustomMenuItem(label);
        menuItem.getStyleClass().add("openExplorerMenuItem");

        menuItem.setOnAction(event -> {
            LOGGER.debug("Explorer menu item clicked");
            KnkMedia media = row.getItem();
            LOGGER.debug("Media item: {}", media);
            if (media != null) {
                try {
                    switch (OSUtils.getOS()) {
                        case WINDOWS -> {
                            LOGGER.debug("Executing Windows explorer command for: {}", media.getAbsolutePath());
                            new ProcessBuilder("explorer", "/select,", media.getAbsolutePath()).start();
                        }
                        case LINUX -> {
                            LOGGER.debug("Executing Linux xdg-open command for: {}", media.getAbsolutePath());
                            new ProcessBuilder("xdg-open", media.getAbsolutePath()).start();
                        }
                        case MAC -> {
                            LOGGER.debug("Executing Mac open command for: {}", media.getAbsolutePath());
                            new ProcessBuilder("open", "-R", media.getAbsolutePath()).start();
                        }
                        case SOLARIS -> {
                            LOGGER.debug("Executing Solaris xdg-open command for: {}", media.getAbsolutePath());
                            new ProcessBuilder("xdg-open", media.getAbsolutePath()).start();
                        }
                    }
                } catch (IOException e) {
                    LOGGER.error("Failed to open explorer: ", e);
                }
            } else {
                LOGGER.warn("Media item is null");
            }
        });

        return menuItem;
    }

    private void markMediaForDeletion(KnkMedia media) {
        markMediaForDeletion(media, true);
    }

    /**
     * Sets the status of the media to be deleted.
     *
     * @param skip skips to the next media file if true
     */
    private void markMediaForDeletion(KnkMedia media, boolean skip) {
        LOGGER.debug("Mark for deletion: {}", media);
        if (!isPlaylistEmpty() && media != null) {
            media.setStatus(MEDIA_STATUS.DELETE);
        }
        playList.refresh();
        if (skip) {
            next();
        }
    }

    private void markMediaForMoving(KnkMedia media) {
        markMediaForMoving(media, true);
    }

    /**
     * Sets the status of the media to be moved to another location.
     *
     * @param skip skips to the next media file in playlist if true
     */
    private void markMediaForMoving(KnkMedia media, boolean skip) {
        LOGGER.debug("Mark for moving: {}", media);
        if (!isPlaylistEmpty() && media != null) {
            media.setStatus(MEDIA_STATUS.MOVE);
        }
        playList.refresh();
        if (skip) {
            next();
        }
    }

    /**
     * Creates a menu item.
     *
     * @return created menu item
     */
    private CustomMenuItem createMenuItem(String tooltipText, String labelText, EventHandler<ActionEvent> actionEventEventHandler,
                                          String styleClass) {
        Label removeLabel = GUIUtil.createLabelWithTooltip(tooltipText, labelText);
        CustomMenuItem customMenuItem = new CustomMenuItem(removeLabel);
        customMenuItem.getStyleClass().add(styleClass);
        customMenuItem.setOnAction(actionEventEventHandler);
        return customMenuItem;
    }

    /**
     * Removes item from playlist and skips to the next media in playlist.
     *
     * @return true if item was removed from playlist successfully, otherwise false
     */
    private boolean removeItem(KnkMedia media) {
        return removeItem(media, true);
    }

    /**
     * Removes item from playlist.
     *
     * @param skip skip to the next media in playlist if true
     * @return true if item was removed from playlist successfully, otherwise false
     */
    private boolean removeItem(KnkMedia media, boolean skip) {
        boolean removed = false;
        if (!isPlaylistEmpty() && media != null) {
            removed = playList.getItems().remove(media);
        }
        if (skip) {
            // TODO: Implement auto-play next when current media ends
        }
        return removed;
    }

    /**
     * Provides the information whether the playlist is empty or not.
     *
     * @return true if playlist is empty, otherwise false.
     */
    private boolean isPlaylistEmpty() {
        return playList.getItems().isEmpty();
    }

    /**
     * TODO: Refactor both play() functions to avoid code duplication.
     * Currently there are separate play() methods for different use cases.
     */
    private void play() {
        play(null);
    }

    private void play(KnkMedia knkMedia) {
        if (embeddedMediaPlayer != null) {

            switch (embeddedMediaPlayer.status().state()) {
                case PLAYING, PAUSED -> embeddedMediaPlayer.controls().pause();
                default -> {

                    if (knkMedia != null) {
                        currentPlayingMedia = knkMedia;
                    }

                    if (currentPlayingMedia == null) {
                        currentPlayingMedia = playList.getItems().get(0);
                    }

                    if (currentPlayingMedia.exists()) {
                        currentPlayingIndex.set(playList.getItems().indexOf(currentPlayingMedia));
                        statusEdited = false;
                        playbackId++;
                        embeddedMediaPlayer.media().play(currentPlayingMedia.getAbsolutePath());
                        playList.getSelectionModel().select(currentPlayingMedia);
                        playList.scrollTo(currentPlayingIndex.get());
                    }
                }
            }
        }
    }

    /**
     * Skips to the previous media file in the playlist and plays it.
     */
    private void previous() {
        ObservableList<KnkMedia> medias = playList.getItems();
        if (currentPlayingMedia != null && medias != null && !medias.isEmpty()) {
            int index = medias.indexOf(currentPlayingMedia);

            try {
                KnkMedia previousMedia = medias.get(index - 1);

                if (previousMedia != null) {
                    embeddedMediaPlayer.controls().stop();
                    play(previousMedia);
                }
            } catch (IndexOutOfBoundsException ex) {

            }
        }
    }

    private void advanceAtVideoEnd() {
        if (currentPlayingMedia == null || !playList.getItems().contains(currentPlayingMedia)) {
            return;
        }
        if (!statusEdited && MEDIA_STATUS.UNPROCESSED.getStatus().equals(currentPlayingMedia.getStatus())) {
            switch (endAction.getValue()) {
                case DELETE -> markMediaForDeletion(currentPlayingMedia, false);
                case MOVE -> markMediaForMoving(currentPlayingMedia, false);
                case SKIP -> { }
            }
        }
        next(false);
    }

    private void next() {
        next(true);
    }

    private void next(boolean promptAtEnd) {
        ObservableList<KnkMedia> medias = playList.getItems();
        int index = medias.indexOf(currentPlayingMedia);
        if (index < 0) {
            return;
        }
        if (index + 1 < medias.size()) {
            embeddedMediaPlayer.controls().stop();
            play(medias.get(index + 1));
        } else if (promptAtEnd) {
            processAllFiles("You have reached the end of the playlist. You can now process all files marked for deletion and moving. ");
        }
    }

    public void stop() {
        playbackId++;
        LOGGER.debug("stop");

        if (embeddedMediaPlayer != null) {
            embeddedMediaPlayer.controls().stop();
            timeSlider.setValue(0);
            playPauseBtn.setText("Play");
            playPauseBtn.setGraphic(playIcon);
        }
    }

    private void release() {
        if (embeddedMediaPlayer != null) {
            embeddedMediaPlayer.release();
        }
        if (mediaPlayerFactory != null) {
            mediaPlayerFactory.release();
        }
    }

    public void stopAndRelease() {
        stop();
        release();
    }

    private void emptyPlaylist() {
        stop();

        boolean onlyUnprocessedFilesInPlaylist = isOnlyUnprocessedFilesInPlaylist();

        Alert alert = AlertUtils.confirm("Empty playlist", "Are you sure to continue?",
                "All items will be removed from the playlist." + (!onlyUnprocessedFilesInPlaylist
                        ? " There are files in the list whose status is changed. If you continue, no files will be deleted or moved."
                        : ""));
        Optional<ButtonType> buttonType = alert.showAndWait();

        if (buttonType.isPresent() && buttonType.get() == ButtonType.OK) {
            playList.getItems().clear();
        }
    }

    private boolean isOnlyUnprocessedFilesInPlaylist() {
        boolean onlyUnprocessedFilesInPlaylist = true;
        for (KnkMedia media : playList.getItems()) {
            if (!MEDIA_STATUS.UNPROCESSED.equals(MEDIA_STATUS.valueOf(media.getStatus()))) {
                onlyUnprocessedFilesInPlaylist = false;
                break;
            }
        }
        return onlyUnprocessedFilesInPlaylist;
    }

    public EmbeddedMediaPlayer getEmbeddedMediaPlayer() {
        return embeddedMediaPlayer;
    }

    public int getDeletedFilesCount() {
        return deletedFilesCount.get();
    }

    public SimpleIntegerProperty deletedFilesCountProperty() {
        return deletedFilesCount;
    }

    public void setDeletedFilesCount(int deletedFilesCount) {
        this.deletedFilesCount.set(deletedFilesCount);
    }

    public long getDeletedFilesSize() {
        return deletedFilesSize.get();
    }

    public SimpleLongProperty deletedFilesSizeProperty() {
        return deletedFilesSize;
    }

    public void setDeletedFilesSize(long deletedFilesSize) {
        this.deletedFilesSize.set(deletedFilesSize);
    }

    public int getCurrentPlayingIndex() {
        return currentPlayingIndex.get();
    }

    public SimpleIntegerProperty currentPlayingIndexProperty() {
        return currentPlayingIndex;
    }

    public void setCurrentPlayingIndex(int currentPlayingIndex) {
        this.currentPlayingIndex.set(currentPlayingIndex);
    }

    private void scanMediaDurationAsync(KnkMedia media) {
        MediaScannerService.getInstance().scanMediaAsync(media, duration -> {
            Platform.runLater(() -> {
                if (duration > 0) {
                    media.setDuration(duration);
                    playList.refresh();
                }
            });
        });
    }

    /**
     * Initialize global keyboard shortcuts.
     */
    private void initKeyboardShortcuts() {
        borderPane.getScene().setOnKeyPressed(event -> {
            String keyText = event.getCode().toString();
            
            switch (keyText) {
                case Constants.SHORTCUT_DELETE:
                    deleteSelectedMedia();
                    break;
                case Constants.SHORTCUT_MOVE:
                    moveSelectedMedia();
                    break;
                case Constants.SHORTCUT_NEXT:
                    next();
                    break;
                case Constants.SHORTCUT_PLAY_PAUSE:
                    play();
                    break;
                case Constants.SHORTCUT_PREVIOUS:
                    previous();
                    break;
                case Constants.SHORTCUT_STOP:
                    stop();
                    break;
            }
        });
    }

    /**
     * Delete the currently selected media from the playlist.
     */
    private void deleteSelectedMedia() {
        KnkMedia selectedMedia = playList.getSelectionModel().getSelectedItem();
        if (selectedMedia != null) {
            markMediaForDeletion(selectedMedia);
        }
    }

    /**
     * Move the currently selected media.
     */
    private void moveSelectedMedia() {
        KnkMedia selectedMedia = playList.getSelectionModel().getSelectedItem();
        if (selectedMedia != null) {
            markMediaForMoving(selectedMedia);
        }
    }

    /**
     * Show keyboard shortcuts dialog.
     */
    private void showKeyboardShortcutsDialog() {
        try {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Keyboard Shortcuts");
            alert.setHeaderText("Keyboard Shortcuts");
            
            // Create content
            VBox content = new VBox(10);
            content.setPadding(new Insets(20));
            
            // Title
            Label title = new Label("Keyboard Shortcuts");
            title.setFont(Font.font("System", FontWeight.BOLD, 16));
            content.getChildren().add(title);
            
            // Shortcuts table
            VBox shortcutsBox = new VBox(5);
            
            addShortcutRow(shortcutsBox, "D", "Delete selected video");
            addShortcutRow(shortcutsBox, "M", "Move selected video");
            addShortcutRow(shortcutsBox, "N", "Next video");
            addShortcutRow(shortcutsBox, "Space", "Play / Pause");
            addShortcutRow(shortcutsBox, "P", "Previous video");
            addShortcutRow(shortcutsBox, "S", "Stop playback");
            
            content.getChildren().add(shortcutsBox);
            
            alert.getDialogPane().setContent(content);
            alert.showAndWait();
        } catch (Exception e) {
            LOGGER.error("Error showing keyboard shortcuts dialog", e);
        }
    }

    /**
     * Add a shortcut row to the shortcuts box.
     */
    private void addShortcutRow(VBox container, String key, String description) {
        HBox row = new HBox(10);
        Label keyLabel = new Label(key);
        keyLabel.setStyle("-fx-font-weight: bold; -fx-background-color: #e0e0e0; -fx-padding: 2 8 2 8; -fx-background-radius: 3;");
        keyLabel.setMinWidth(80);
        Label descLabel = new Label(description);
        row.getChildren().addAll(keyLabel, descLabel);
        container.getChildren().add(row);
    }


}

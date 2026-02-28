package org.sehkah.ddon.tools.extractor.desktop.view.map;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.image.*;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import lombok.extern.slf4j.Slf4j;
import org.sehkah.ddon.tools.extractor.api.io.BinaryReader;
import org.sehkah.ddon.tools.extractor.api.io.BufferReader;
import org.sehkah.ddon.tools.extractor.api.serialization.SerializationFormat;
import org.sehkah.ddon.tools.extractor.common.logic.resource.ClientResourceFileManager;
import org.sehkah.ddon.tools.extractor.common.logic.resource.entity.Archive;
import org.sehkah.ddon.tools.extractor.common.logic.resource.entity.texture.DirectDrawSurface;
import org.sehkah.ddon.tools.extractor.common.logic.resource.entity.texture.Texture;
import org.sehkah.ddon.tools.extractor.desktop.controller.MenuController;
import org.sehkah.ddon.tools.extractor.desktop.model.error.TechnicalException;
import org.sehkah.ddon.tools.extractor.desktop.model.io.ResourceUtil;
import org.sehkah.ddon.tools.extractor.desktop.view.MenuView;
import org.sehkah.ddon.tools.extractor.season3.logic.resource.ClientResourceFileManagerSeason3;
import org.sehkah.ddon.tools.extractor.season3.logic.resource.entity.ui.GUIMapSetting;
import org.sehkah.ddon.tools.extractor.season3.logic.resource.entity.ui.GUIMapSettingData;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.IntBuffer;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

import static org.sehkah.ddon.tools.extractor.desktop.view.util.FxmlUtil.loadFxml;

@Slf4j
public class MapMenuViewImpl implements MenuView {
    @FXML
    private StackPane contentPane;
    @FXML
    private ImageView mapImageView;

    private Map<String, MapMenuPreset> presets;
    private Map<String, MapDataSettings> mapDataSettings;
    private MenuController controller;
    private Stage stage;

    public MapMenuViewImpl() {

    }

    public MapMenuViewImpl(MenuController controller) {
        this.controller = controller;
    }

    private static void loadTile(ClientResourceFileManager clientResourceFileManager, Path arcFilePath, PixelWriter mapWriter, int x, int tileWidth, int y, int tileHeight) {
        BufferReader bufferReader = new BinaryReader(ResourceUtil.loadFile(arcFilePath));
        Archive tileArc = clientResourceFileManager.deserialize(arcFilePath, bufferReader);

        Map.Entry<String, byte[]> texResource = null;
        for (Map.Entry<String, byte[]> tileArcEntry : tileArc.getResourceFiles().entrySet()) {
            if (tileArcEntry.getKey().endsWith(".tex")) {
                texResource = tileArcEntry;
                break;
            }
            // TODO: deal with rFieldMapData that is sometimes available next to the texture files
        }
        Texture mapTileTexture = clientResourceFileManager.deserialize(Paths.get(texResource.getKey()), new BinaryReader(texResource.getValue()));

//                    String fileName = "/season3/field000/field000_m00_%02d%02d_%02d00.tex".formatted(y, x, floor);
//                    Texture mapTileTexture = clientResourceFileManager.deserialize(Paths.get(fileName), new BinaryReader(ResourceUtil.loadResourceFile(fileName)));
        DirectDrawSurface mapTileDds = mapTileTexture.toDirectDrawSurface();
        ByteArrayInputStream mapTileStream = new ByteArrayInputStream(clientResourceFileManager.getSerializer(texResource.getKey() + ".dds", mapTileDds).serializeResource(mapTileDds));

        Image image = new Image(mapTileStream);
        PixelReader imageReader = image.getPixelReader();
        mapWriter.setPixels(x * tileWidth, y * tileHeight, tileWidth, tileHeight, imageReader, 0, 0);
    }

    private static void loadTransparentFillerTile(PixelWriter mapWriter, int x, int tileWidth, int y, int tileHeight) {
        WritablePixelFormat<IntBuffer> intArgbPreInstance = PixelFormat.getIntArgbPreInstance();
        int[] tileBytes = new int[tileWidth * tileHeight];
        Arrays.fill(tileBytes, 0x00000000);
        mapWriter.setPixels(x * tileWidth, y * tileHeight, tileWidth, tileHeight, intArgbPreInstance, tileBytes, 0, 0);
    }

    @Override
    public void start(Stage stage) {
        log.debug("Starting stage");
        try {
            this.stage = loadFxml("map-menu.fxml", "i18n/map-menu", this, Locale.ENGLISH);
            setupListeners();
            setupData();
            this.stage.centerOnScreen();
            this.stage.setOnCloseRequest(e -> {
                log.debug("Close request");
                controller.handleCloseRequest();
            });
            this.stage.show();
        } catch (IOException e) {
            log.error("Failed to start stage.", e);
            throw new TechnicalException(e);
        }
        log.debug("Started stage");
    }

    private void setupData() {
        log.debug("Attempting to load map menu presets");
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        mapper.findAndRegisterModules();
        try {
            String presetsContent = ResourceUtil.loadResourceString("/map-menu-presets.yaml");
            presets = mapper.readValue(presetsContent, new TypeReference<>() {
            });
            String mapDataSettingsContent = ResourceUtil.loadResourceString("/map-data-settings.yaml");
            mapDataSettings = mapper.readValue(mapDataSettingsContent, new TypeReference<>() {
            });
        } catch (IOException e) {
            log.error("Failed to load presets.", e);
            throw new TechnicalException(e);
        }
        MapMenuPreset season3 = presets.get("season3");
        ClientResourceFileManager clientResourceFileManager = new ClientResourceFileManagerSeason3(season3.getClientRootFolder(), season3.getClientTranslationFile(), SerializationFormat.json, true);

        MapDataSettings field000 = mapDataSettings.get("rm105_m00");

        BufferReader bufferReader = new BinaryReader(ResourceUtil.loadFile(season3.getClientRootFolder().resolve(field000.getGuiMapArcFile())));
        Archive gmpArc = clientResourceFileManager.deserialize(field000.getGuiMapArcFile(), bufferReader);
        Map.Entry<String, byte[]> guiMapResource = gmpArc.getResourceFiles().entrySet().iterator().next();
        GUIMapSetting guiMapSetting = clientResourceFileManager.deserialize(Paths.get(guiMapResource.getKey()), new BinaryReader(guiMapResource.getValue()));

        // C:\DDON\nativePC\rom\\ui\02_map\map\field000
        Path gmpParent = season3.getClientRootFolder().resolve(field000.getGuiMapArcFile().getParent());
        // field000_m00.arc
        Path gmpFileName = field000.getGuiMapArcFile().getFileName();
        // field000_m00
        String gmpFileNameWithoutExtension = gmpFileName.toString().substring(0, gmpFileName.toString().indexOf('.'));
        // Get all unique floor IDs, iterate over X Y floorId, then check if texture exists, if yes, take it, if not, use a transparent fill
        // For fields floorbasesizeID corresponds to m(BASESIZEID)_, but the file name of the GMP could be taken as a sample
        // For LBs this information is not provided and has to be taken from the file name


        // Some pd* and rm* maps contain additionally '_ID' in the pattern
        String arcFileNameFormat = gmpParent.toString() + '/' + gmpFileNameWithoutExtension + "_%02d%02d_%02d00.arc";

        setupImageMap(clientResourceFileManager, guiMapSetting, arcFileNameFormat);
    }

    private void setupImageMap(ClientResourceFileManager clientResourceFileManager, GUIMapSetting guiMapSetting, String arcFileNameFormat) {
        int floors = guiMapSetting.getArray().stream().map(GUIMapSettingData::getFloorId).collect(Collectors.toSet()).size();
        int textureNumX = (int) guiMapSetting.getTextureNumX();
        int textureNumY = (int) guiMapSetting.getTextureNumY();

        // TODO: Probe for tile width and height since the calculations can be unreliable
//        String fileName = "/season3/field000/field000_m00_%02d%02d_%02d00.tex".formatted(y, x, floor);
//        Texture mapTileTexture = clientResourceFileManager.deserialize(Paths.get(fileName), new BinaryReader(ResourceUtil.loadResourceFile(fileName)));
        int tileWidth = 512;
        int tileHeight = 512;
        int width = tileWidth * textureNumX;
        int height = tileHeight * textureNumY;

        List<Image> maps = new ArrayList<>();
        for (int floor = 0; floor < floors; floor++) {
            WritableImage map = new WritableImage(width, height);
            PixelWriter mapWriter = map.getPixelWriter();
            for (int y = 0; y < textureNumY; y++) {
                for (int x = 0; x < textureNumX; x++) {
                    String arcFile = arcFileNameFormat.formatted(y, x, floor);
                    Path arcFilePath = Paths.get(arcFile);
                    // There is an actual texture behind this tile coordinate, load it
                    if (arcFilePath.toFile().exists()) {
                        loadTile(clientResourceFileManager, arcFilePath, mapWriter, x, tileWidth, y, tileHeight);
                    } else {
                        // Handle special case in pd* and rm* files
                        Path arcFilePathv2 = Paths.get(arcFile.replace(".arc", "_ID.arc"));
                        if (arcFilePathv2.toFile().exists()) {
                            loadTile(clientResourceFileManager, arcFilePathv2, mapWriter, x, tileWidth, y, tileHeight);
                        } else {
                            // No resource, use a filler texture
                            loadTransparentFillerTile(mapWriter, x, tileWidth, y, tileHeight);
                        }
                    }
                }
            }
            maps.add(map);
        }

        Image map = maps.get(0);

        // TODO: deal with floors
        mapImageView.setImage(map);
        mapImageView.setPreserveRatio(true);


        mapImageView.fitWidthProperty().bind(contentPane.widthProperty());
        mapImageView.fitHeightProperty().bind(contentPane.heightProperty());

        mapImageView.setViewport(new Rectangle2D(0, 0, 1024, 1024));

        ObjectProperty<Point2D> mouseDown = new SimpleObjectProperty<>();

        mapImageView.setOnMousePressed(e -> {
            Point2D mousePress = imageViewToImage(mapImageView, new Point2D(e.getX(), e.getY()));
            mouseDown.set(mousePress);
        });

        mapImageView.setOnMouseDragged(e -> {
            Point2D dragPoint = imageViewToImage(mapImageView, new Point2D(e.getX(), e.getY()));
            shift(mapImageView, dragPoint.subtract(mouseDown.get()));
            mouseDown.set(imageViewToImage(mapImageView, new Point2D(e.getX(), e.getY())));
        });

        int MIN_PIXELS = 512;
        mapImageView.setOnScroll(e -> {
            double delta = -e.getDeltaY();
            Rectangle2D viewport = mapImageView.getViewport();

            double scale = clamp(Math.pow(1.005, delta),  // altered the value from 1.01to zoom slower
                    // don't scale so we're zoomed in to fewer than MIN_PIXELS in any direction:
                    Math.min(MIN_PIXELS / viewport.getWidth(), MIN_PIXELS / viewport.getHeight()),
                    // don't scale so that we're bigger than image dimensions:
                    Math.max(width / viewport.getWidth(), height / viewport.getHeight())
            );
            if (scale != 1.0) {
                Point2D mouse = imageViewToImage(mapImageView, new Point2D(e.getX(), e.getY()));

                double newWidth = viewport.getWidth();
                double newHeight = viewport.getHeight();
                double imageViewRatio = (mapImageView.getFitWidth() / mapImageView.getFitHeight());
                double viewportRatio = (newWidth / newHeight);
                if (viewportRatio < imageViewRatio) {
                    // adjust width to be proportional with height
                    newHeight = newHeight * scale;
                    newWidth = newHeight * imageViewRatio;
                    if (newWidth > map.getWidth()) {
                        newWidth = map.getWidth();
                    }
                } else {
                    // adjust height to be proportional with width
                    newWidth = newWidth * scale;
                    newHeight = newWidth / imageViewRatio;
                    if (newHeight > map.getHeight()) {
                        newHeight = map.getHeight();
                    }
                }

                // To keep the visual point under the mouse from moving, we need
                // (x - newViewportMinX) / (x - currentViewportMinX) = scale
                // where x is the mouse X coordinate in the image
                // solving this for newViewportMinX gives
                // newViewportMinX = x - (x - currentViewportMinX) * scale
                // we then clamp this value so the image never scrolls out
                // of the imageview:
                double newMinX = 0;
                if (newWidth < map.getWidth()) {
                    newMinX = clamp(mouse.getX() - (mouse.getX() - viewport.getMinX()) * scale,
                            0, width - newWidth);
                }
                double newMinY = 0;
                if (newHeight < map.getHeight()) {
                    newMinY = clamp(mouse.getY() - (mouse.getY() - viewport.getMinY()) * scale,
                            0, height - newHeight);
                }

                mapImageView.setViewport(new Rectangle2D(newMinX, newMinY, newWidth, newHeight));
            }
        });
    }

    // shift the viewport of the imageView by the specified delta, clamping so
    // the viewport does not move off the actual image:
    private void shift(ImageView imageView, Point2D delta) {
        Rectangle2D viewport = imageView.getViewport();
        double width = imageView.getImage().getWidth();
        double height = imageView.getImage().getHeight();
        double maxX = width - viewport.getWidth();
        double maxY = height - viewport.getHeight();
        double minX = clamp(viewport.getMinX() - delta.getX(), 0, maxX);
        double minY = clamp(viewport.getMinY() - delta.getY(), 0, maxY);
        if (minX < 0.0) {
            minX = 0.0;
        }
        if (minY < 0.0) {
            minY = 0.0;
        }
        imageView.setViewport(new Rectangle2D(minX, minY, viewport.getWidth(), viewport.getHeight()));
    }

    private double clamp(double value, double min, double max) {
        if (value < min)
            return min;
        if (value > max)
            return max;
        return value;
    }

    // convert mouse coordinates in the imageView to coordinates in the actual image:
    private Point2D imageViewToImage(ImageView imageView, Point2D imageViewCoordinates) {
        double xProportion = imageViewCoordinates.getX() / imageView.getBoundsInLocal().getWidth();
        double yProportion = imageViewCoordinates.getY() / imageView.getBoundsInLocal().getHeight();

        Rectangle2D viewport = imageView.getViewport();
        return new Point2D(
                viewport.getMinX() + xProportion * viewport.getWidth(),
                viewport.getMinY() + yProportion * viewport.getHeight());
    }


    private void setupListeners() {

    }

    @Override
    public Stage getStage() {
        return stage;
    }

    @Override
    public void updateProgress(double progress) {
    }
}

package net.sky0808.uploader;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import okhttp3.*;

import java.io.File;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

public class MainApp extends Application {

    private final OkHttpClient client = new OkHttpClient();
    private final Gson gson = new Gson();
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private TextField serverField;
    private DatePicker datePicker;
    private ComboBox<String> typeCombo;
    private TextField newTypeField;
    private Button addTypeBtn;
    private Button refreshTypesBtn;
    private Label serviceIdLabel;
    private TextArea logArea;
    private long serviceId = 0;

    @Override
    public void start(Stage stage) {
        serverField = new TextField("http://live.sky0808.net/worship"); // ✅ 윈도우에서는 맥 IP로
        datePicker = new DatePicker(LocalDate.now());
        typeCombo = new ComboBox<>();
        typeCombo.setEditable(false);
        typeCombo.getItems().add("주일1부");
        typeCombo.getSelectionModel().selectFirst();

        // 예배타입 추가/새로고침
        newTypeField = new TextField();
        newTypeField.setPromptText("예배타입 추가");
        newTypeField.setPrefWidth(160);

        addTypeBtn = new Button("추가");
        addTypeBtn.setOnAction(e -> addServiceType());

        refreshTypesBtn = new Button("새로고침");
        refreshTypesBtn.setOnAction(e -> fetchServiceTypes());

        var connectBtn = new Button("연결(ensure)");
        connectBtn.setOnAction(e -> doEnsure());

        serviceIdLabel = new Label("serviceId = (미연결)");

        var top = new GridPane();
        top.setHgap(10);
        top.setVgap(10);
        top.setPadding(new Insets(12));
        top.add(new Label("서버"), 0, 0);
        top.add(serverField, 1, 0);
        top.add(new Label("날짜"), 0, 1);
        top.add(datePicker, 1, 1);
        top.add(new Label("예배타입"), 0, 2);
        var typeRow = new HBox(8, typeCombo, newTypeField, addTypeBtn, refreshTypesBtn);
        top.add(typeRow, 1, 2);
        top.add(connectBtn, 2, 2);
        top.add(serviceIdLabel, 1, 3);

        ColumnConstraints c0 = new ColumnConstraints();
        c0.setMinWidth(60);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        top.getColumnConstraints().addAll(c0, c1, new ColumnConstraints(120));

        var dropPane = new StackPane();
        dropPane.setPadding(new Insets(20));
        dropPane.setStyle("-fx-border-color: #888; -fx-border-width: 2; -fx-border-style: dashed; -fx-background-color: #f7f7f7;");
        var dropLabel = new Label("여기에 이미지 파일을 끌어다 놓으세요 (jpg/png/gif 등)\n※ 먼저 ‘연결(ensure)’로 serviceId를 만든 뒤 업로드됩니다.");
        dropLabel.setStyle("-fx-font-size: 14;");
        dropPane.getChildren().add(dropLabel);

        dropPane.setOnDragOver(event -> {
            Dragboard db = event.getDragboard();
            if (db.hasFiles()) event.acceptTransferModes(TransferMode.COPY);
            event.consume();
        });

        dropPane.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                success = true;
                List<File> files = db.getFiles();
                for (File f : files) uploadFile(f);
            }
            event.setDropCompleted(success);
            event.consume();
        });

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefRowCount(12);

        var root = new BorderPane();
        root.setTop(top);
        root.setCenter(dropPane);
        root.setBottom(logArea);
        BorderPane.setMargin(logArea, new Insets(12));

        stage.setTitle("Worship Image Uploader (Desktop)");
        stage.setScene(new Scene(root, 900, 600));
        stage.show();

        // 앱 시작 시 예배타입 리스트 로드
        fetchServiceTypes();
    }

    private String baseUrl() {
        String base = serverField.getText() == null ? "" : serverField.getText().trim();
        // trailing slash 제거 (http://host/worship/ -> http://host/worship)
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        return base;
    }

    private void fetchServiceTypes() {
        io.execute(() -> {
            try {
                String base = baseUrl();
                Request req = new Request.Builder().url(base + "/api/service/types").get().build();
                try (Response res = client.newCall(req).execute()) {
                    if (!res.isSuccessful()) {
                        log("types 로드 실패: HTTP " + res.code());
                        return;
                    }
                    String json = res.body().string();
                    Type t = new TypeToken<List<String>>(){}.getType();
                    List<String> types = gson.fromJson(json, t);
                    Platform.runLater(() -> {
                        typeCombo.getItems().clear();
                        if (types != null && !types.isEmpty()) {
                            typeCombo.getItems().addAll(types);
                            typeCombo.getSelectionModel().selectFirst();
                        } else {
                            typeCombo.getItems().add("주일1부");
                            typeCombo.getSelectionModel().selectFirst();
                        }
                    });
                }
            } catch (Exception ex) {
                log("types 로드 예외: " + ex.getMessage());
            }
        });
    }

    private void addServiceType() {
        String name = newTypeField.getText() == null ? "" : newTypeField.getText().trim();
        if (name.isEmpty()) {
            log("예배타입을 입력하세요.");
            return;
        }
        io.execute(() -> {
            try {
                String base = baseUrl();
                RequestBody body = new FormBody.Builder()
                        .add("name", name)
                        .build();

                Request req = new Request.Builder()
                        .url(base + "/api/service/types")
                        .post(body)
                        .build();

                try (Response res = client.newCall(req).execute()) {
                    String json = res.body() != null ? res.body().string() : "";
                    if (!res.isSuccessful()) {
                        log("타입 추가 실패: HTTP " + res.code() + (json.isEmpty() ? "" : (" / " + json)));
                        return;
                    }
                    log("타입 추가 OK: " + name);
                    Platform.runLater(() -> newTypeField.clear());
                    // 추가 후 리스트 재로딩
                    fetchServiceTypes();
                }
            } catch (Exception ex) {
                log("타입 추가 예외: " + ex.getMessage());
            }
        });
    }

    private void doEnsure() {
        io.execute(() -> {
            try {
                String base = baseUrl();
                String date = datePicker.getValue().toString();
                String type = typeCombo.getValue();

                RequestBody body = new FormBody.Builder()
                        .add("date", date)
                        .add("type", type)
                        .build();

                Request req = new Request.Builder()
                        .url(base + "/api/service/ensure")
                        .post(body)
                        .build();

                try (Response res = client.newCall(req).execute()) {
                    String json = res.body().string();
                    if (!res.isSuccessful()) {
                        log("ensure 실패: HTTP " + res.code() + " / " + json);
                        return;
                    }
                    var obj = gson.fromJson(json, java.util.Map.class);
                    double sid = (double) obj.get("serviceId");
                    serviceId = (long) sid;

                    Platform.runLater(() -> serviceIdLabel.setText("serviceId = " + serviceId));
                    log("ensure OK -> serviceId=" + serviceId + " (date=" + date + ", type=" + type + ")");
                }
            } catch (Exception ex) {
                log("ensure 예외: " + ex.getMessage());
            }
        });
    }

    private void uploadFile(File file) {
        if (serviceId <= 0) {
            log("업로드 불가: 먼저 ‘연결(ensure)’로 serviceId를 만드세요.");
            return;
        }
        io.execute(() -> {
            try {
                String base = baseUrl();
                String mime = Files.probeContentType(file.toPath());
                if (mime == null) mime = "application/octet-stream";

                RequestBody fileBody = RequestBody.create(file, MediaType.parse(mime));
                MultipartBody body = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("file", file.getName(), fileBody)
                        .build();

                Request req = new Request.Builder()
                        .url(base + "/api/service/" + serviceId + "/upload")
                        .post(body)
                        .build();

                try (Response res = client.newCall(req).execute()) {
                    String json = res.body().string();
                    if (!res.isSuccessful()) {
                        log("upload 실패: " + file.getName() + " / HTTP " + res.code() + " / " + json);
                        return;
                    }
                    log("upload OK: " + file.getName() + " -> " + json);
                }
            } catch (Exception ex) {
                log("upload 예외: " + file.getName() + " / " + ex.getMessage());
            }
        });
    }

    private void log(String msg) {
        Platform.runLater(() -> {
            logArea.appendText(msg + "\n");
        });
    }

    public static void main(String[] args) {
        launch();
    }
}
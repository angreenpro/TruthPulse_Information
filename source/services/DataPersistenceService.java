package services;

import abstracts.User;
import exceptions.InvalidUserDataException;
import exceptions.TruthPulseException;
import interfaces.CsvExportable;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Dịch vụ đọc kịch bản mạng xã hội từ file văn bản và xuất báo cáo CSV thông qua {@link CsvExportable}.
 * Sử dụng try-with-resources để đảm bảo đóng luồng I/O an toàn.
 */
public class DataPersistenceService {
    private final UserFactory userFactory;

    public DataPersistenceService() {
        this(new UserFactory());
    }

    public DataPersistenceService(UserFactory userFactory) {
        this.userFactory = Objects.requireNonNull(userFactory, "UserFactory khong duoc null");
    }

    public List<String> loadScenario(String filePath, SocialNetwork network) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Duong dan file khong duoc rong");
        }
        return loadScenario(Path.of(filePath), network);
    }

    /**
     * Nạp dữ liệu User và quan hệ Follow từ file kịch bản.
     * Nếu một dòng gây ra {@link TruthPulseException}, lỗi được ghi nhận vào danh sách trả về
     * và hệ thống tiếp tục đọc các dòng kế tiếp mà không bị gián đoạn.
     */
    public List<String> loadScenario(Path filePath, SocialNetwork network) throws IOException {
        Objects.requireNonNull(filePath, "Path khong duoc null");
        Objects.requireNonNull(network, "SocialNetwork khong duoc null");

        List<String> errorLogs = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String rawLine;
            int lineNumber = 0;
            while ((rawLine = reader.readLine()) != null) {
                lineNumber++;
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) {
                    continue;
                }

                try {
                    String upper = line.toUpperCase(Locale.ROOT);
                    if (upper.startsWith("RECORDTYPE,") || upper.startsWith("RECORDTYPE|")) {
                        continue;
                    }
                    if (upper.startsWith("FOLLOW|") || upper.startsWith("FOLLOW,")) {
                        String[] tokens = UserFactory.parseScenarioTokens(line);
                        if (tokens.length != 3) {
                            throw new InvalidUserDataException(
                                    "Dong FOLLOW phai co dung 3 cot (FOLLOW,author,follower): " + line);
                        }
                        network.addFollow(tokens[1], tokens[2]);
                    } else {
                        User user = userFactory.create(line);
                        network.addUser(user);
                    }
                } catch (TruthPulseException e) {
                    errorLogs.add("[Dong " + lineNumber + "] " + e.getFormattedMessage());
                }
            }
        }
        return Collections.unmodifiableList(errorLogs);
    }

    public <T extends CsvExportable> void exportCsv(String filePath, List<T> items) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Duong dan file CSV khong duoc rong");
        }
        exportCsv(Path.of(filePath), items);
    }

    /**
     * Xuất danh sách đối tượng {@link CsvExportable} ra file CSV chuẩn UTF-8.
     */
    public <T extends CsvExportable> void exportCsv(Path filePath, List<T> items) throws IOException {
        Objects.requireNonNull(filePath, "Path CSV khong duoc null");
        Objects.requireNonNull(items, "Danh sach xuat CSV khong duoc null");

        Path parent = filePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            if (!items.isEmpty()) {
                writer.write(items.get(0).getCsvHeader());
                writer.newLine();
                for (T item : items) {
                    writer.write(item.toCsvRow());
                    writer.newLine();
                }
            }
        }
    }
}
